package io.gitee.dqcer.mcdull.common.audit;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.JSONWriter;
import io.gitee.dqcer.mcdull.framework.base.constants.SymbolConstants;
import lombok.Getter;
import lombok.Setter;

import java.lang.reflect.Field;
import java.util.*;

/**
 * @author dqcer
 */
public class AuditUtil {

    public static <T extends Audit> List<FieldDiff> compare(T after) {
        if (after == null) {
            return Collections.emptyList();
        }
        JSONObject beforeJson = toJsonObject(after);
        List<FieldDiff> fieldDiffList = new ArrayList<>();
        for (Map.Entry<String, Object> entry : beforeJson.entrySet()) {
            String key = entry.getKey();
            Object afterValue = entry.getValue();
            Field field = ReflectUtil.getField(after.getClass(), key);
            AuditDescription annotation = field.getAnnotation(AuditDescription.class);
            if (null != annotation) {
                FieldDiff diff = getFieldDiff(annotation, afterValue);
                fieldDiffList.add(diff);
            }
        }
        CollUtil.sort(fieldDiffList, (o1, o2) -> NumberUtil.compare(o1.description.sort(), o2.description.sort()));
        return fieldDiffList;
    }

    public static <T extends Audit> List<FieldDiff> compare(T before, T after) {
        JSONObject beforeJson = toJsonObject(before);
        JSONObject afterJson = toJsonObject(after);

        List<FieldDiff> fieldDiffList = new ArrayList<>();
        for (Map.Entry<String, Object> entry : beforeJson.entrySet()) {
            String key = entry.getKey();
            Object beforeValue = entry.getValue();
            Object afterValue = afterJson.get(key);
            if (!Objects.equals(afterValue, beforeValue)) {
                Field field = ReflectUtil.getField(before.getClass(), key);
                AuditDescription annotation = field.getAnnotation(AuditDescription.class);
                if (null != annotation) {
                    FieldDiff diff = getFieldDiff(annotation, afterValue);
                    diff.setBeforeValue(renderValue(beforeValue, annotation));
                    fieldDiffList.add(diff);
                }
            }
        }
        CollUtil.sort(fieldDiffList, (o1, o2) -> NumberUtil.compare(o1.description.sort(), o2.description.sort()));
        return fieldDiffList;
    }

    /**
     * 转成保留 null 字段的 JSON 视图：字段被清空成 null 时，也要能被比对出来。
     */
    private static JSONObject toJsonObject(Object bean) {
        return JSON.parseObject(JSON.toJSONString(bean, JSONWriter.Feature.WriteNulls));
    }

    private static FieldDiff getFieldDiff(AuditDescription annotation, Object afterValue) {
        FieldDiff diff = new FieldDiff();
        diff.setDescription(annotation);
        diff.setAfterValue(renderValue(afterValue, annotation));
        diff.setFieldName(annotation.label());
        diff.setSortOrder(annotation.sort());
        return diff;
    }

    /**
     * 按字段声明的展示形态把值渲染成审计文本。
     *
     * <p>入参来自 JSON 视图，集合为 {@code JSONArray}（实现 List），对象为 {@code JSONObject}
     * （实现 Map），故统一按 Collection / Map 接口处理，不绑定 fastjson2 具体类型。</p>
     */
    private static String renderValue(Object value, AuditDescription description) {
        if (value == null) {
            return StrUtil.EMPTY;
        }
        return switch (description.kind()) {
            case SCALAR -> renderScalar(value, description);
            case MULTI_SELECT -> renderMultiSelect(value, description);
            case TABLE -> renderTable(value);
            case TREE -> renderTree(value, description);
        };
    }

    private static String renderScalar(Object value, AuditDescription description) {
        if (value instanceof Date date) {
            return DateUtil.format(date, description.datePattern());
        }
        return Convert.toStr(value, StrUtil.EMPTY);
    }

    /** 下拉多选：集合元素取显示名，逗号连接 */
    private static String renderMultiSelect(Object value, AuditDescription description) {
        Collection<?> items = asCollection(value);
        if (items.isEmpty()) {
            return StrUtil.EMPTY;
        }
        StringJoiner joiner = new StringJoiner(SymbolConstants.COMMA + SymbolConstants.SPACE);
        for (Object item : items) {
            String label = itemLabel(item, description.itemLabelField());
            if (StrUtil.isNotBlank(label)) {
                joiner.add(label);
            }
        }
        return joiner.toString();
    }

    /** 表格：每行 key=value，行间分号 */
    private static String renderTable(Object value) {
        Collection<?> rows = asCollection(value);
        if (rows.isEmpty()) {
            return StrUtil.EMPTY;
        }
        StringJoiner rowJoiner = new StringJoiner("；");
        for (Object row : rows) {
            if (row instanceof Map<?, ?> map) {
                StringJoiner cellJoiner = new StringJoiner(SymbolConstants.COMMA + SymbolConstants.SPACE);
                map.forEach((k, v) -> cellJoiner.add(StrUtil.format("{}={}", k, Convert.toStr(v, StrUtil.EMPTY))));
                rowJoiner.add(cellJoiner.toString());
            } else {
                rowJoiner.add(Convert.toStr(row, StrUtil.EMPTY));
            }
        }
        return rowJoiner.toString();
    }

    /** 树形：递归展开为 父 / 子 / 孙 路径，多根用分号 */
    private static String renderTree(Object value, AuditDescription description) {
        List<String> paths = new ArrayList<>();
        for (Object root : asCollection(value)) {
            collectTreePaths(root, description.itemLabelField(), new ArrayList<>(), paths);
        }
        return String.join("；", paths);
    }

    private static void collectTreePaths(Object node, String labelField, List<String> path, List<String> out) {
        if (!(node instanceof Map<?, ?> map)) {
            return;
        }
        String label = itemLabel(map, labelField);
        if (StrUtil.isBlank(label)) {
            return;
        }
        List<String> next = new ArrayList<>(path);
        next.add(label);
        Object children = map.get("children");
        Collection<?> childList = asCollection(children);
        if (childList.isEmpty()) {
            out.add(String.join(" / ", next));
        } else {
            for (Object child : childList) {
                collectTreePaths(child, labelField, next, out);
            }
        }
    }

    /** 集合元素/树节点的显示名：优先取指定字段，否则取标量本身 */
    private static String itemLabel(Object item, String labelField) {
        if (item == null) {
            return StrUtil.EMPTY;
        }
        if (item instanceof Map<?, ?> map && StrUtil.isNotBlank(labelField)) {
            return Convert.toStr(map.get(labelField), StrUtil.EMPTY);
        }
        return Convert.toStr(item, StrUtil.EMPTY);
    }

    private static Collection<?> asCollection(Object value) {
        if (value instanceof Collection<?> collection) {
            return collection;
        }
        return Collections.emptyList();
    }

    public static <T extends Audit> String compareStr(T before) {
        List<FieldDiff> list = compare(before);
        StringBuilder builder = new StringBuilder();
        builder.append(before.prefix());
        builder.append(before.tagCharacter()[0]);
        StringJoiner result = new StringJoiner(SymbolConstants.COMMA + SymbolConstants.SPACE);
        for (FieldDiff diff : list) {
            Object beforeValue = diff.getBeforeValue();
            StringBuilder one = new StringBuilder();
            AuditDescription description = diff.getDescription();
            boolean dateType = beforeValue instanceof Date;
            String val = dateType ? DateUtil.format((Date) beforeValue, description.datePattern())
                    : Convert.toStr(beforeValue, StrUtil.EMPTY);
            if (StrUtil.isNotBlank(val)) {
                one.append(StrUtil.format("{}{}", description.label(), before.separate()));
                one.append(StrUtil.format("{}{}{}",
                        description.tagCharacter()[0],
                        val,
                        description.tagCharacter()[1]));
                result.add(one);
            }
        }
        builder.append(result);
        builder.append(before.tagCharacter()[1]);
        return builder.toString();
    }

    public static <T extends Audit> String compareStr(List<FieldDiff> list, boolean update) {
        StringJoiner result = new StringJoiner(SymbolConstants.COMMA + SymbolConstants.SPACE);
        list.sort((o1, o2) -> NumberUtil.compare(o1.getSortOrder(), o2.getSortOrder()));
        for (FieldDiff diff : list) {
            StringBuilder one = new StringBuilder();
            if (update) {
                one.append(StrUtil.format("{}: '{}' {} '{}'",
                        diff.getFieldName(), diff.getBeforeValue(), "更新为", diff.getAfterValue()));
            } else {
                one.append(StrUtil.format("{}: '{}'", diff.getFieldName(), diff.getBeforeValue()));
            }
            result.add(one);
        }
        return result.toString();
    }

    public static <T extends Audit> String compareStr(T before, T after) {
        List<FieldDiff> list = compare(before, after);
        StringBuilder builder = new StringBuilder();
        builder.append(before.prefix());
        builder.append(before.tagCharacter()[0]);
        StringJoiner result = new StringJoiner(SymbolConstants.COMMA + SymbolConstants.SPACE);

        for (FieldDiff diff : list) {
            Object afterValue = diff.getAfterValue();
            Object beforeValue = diff.getBeforeValue();
            if (ObjectUtil.notEqual(beforeValue, afterValue)) {
                StringBuilder one = new StringBuilder();
                AuditDescription description = diff.getDescription();
                one.append(StrUtil.format("{}{}", description.label(), before.separate()));
                one.append(StrUtil.format("{}{}{}",
                        description.tagCharacter()[0],
                        Convert.toStr(beforeValue, StrUtil.EMPTY),
                        description.tagCharacter()[1]));
                one.append(description.to());
                one.append(StrUtil.format("{}{}{}",
                        description.tagCharacter()[0],
                        Convert.toStr(afterValue, StrUtil.EMPTY),
                        description.tagCharacter()[1]));

                result.add(one);
            }
        }
        builder.append(result);
        builder.append(before.tagCharacter()[1]);
        return builder.toString();
    }


    @Setter
    @Getter
    public static class FieldDiff {

        private AuditDescription description;
        private String beforeValue;
        private String afterValue;
        private String fieldName;
        private Integer sortOrder;

    }
}
