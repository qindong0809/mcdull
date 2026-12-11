package io.gitee.dqcer.mcdull.common.audit;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 展示形态示例：下拉多选 / 表格 / 树形在审计 diff 中的渲染。
 *
 * <p>断言直接针对 {@link AuditUtil.FieldDiff} 的渲染值，避免耦合 compareStr 的拼接格式
 * 与 Map 的迭代顺序。</p>
 */
class AuditValueKindTest {

    @Test
    void multiSelectRendersScalarLabels() {
        UiAuditBean before = new UiAuditBean();
        before.setRoles(List.of("admin"));

        UiAuditBean after = new UiAuditBean();
        after.setRoles(List.of("admin", "editor", "viewer"));

        AuditUtil.FieldDiff diff = onlyDiff(before, after);

        assertEquals("admin", diff.getBeforeValue());
        assertEquals("admin, editor, viewer", diff.getAfterValue());
    }

    @Test
    void multiSelectRendersLabelsFromObjectItems() {
        UiAuditBean before = new UiAuditBean();
        before.setDepartments(List.of(row("name", "研发部")));

        UiAuditBean after = new UiAuditBean();
        after.setDepartments(List.of(row("name", "研发部"), row("name", "市场部")));

        AuditUtil.FieldDiff diff = onlyDiff(before, after);

        assertEquals("研发部", diff.getBeforeValue());
        assertEquals("研发部, 市场部", diff.getAfterValue());
    }

    @Test
    void tableRendersRowsAsKeyValuePairs() {
        UiAuditBean before = new UiAuditBean();
        before.setDetails(List.of(row("name", "张三", "age", 18)));

        UiAuditBean after = new UiAuditBean();
        after.setDetails(List.of(row("name", "张三", "age", 19), row("name", "李四", "age", 20)));

        AuditUtil.FieldDiff diff = onlyDiff(before, after);

        assertEquals("name=张三, age=18", diff.getBeforeValue());
        assertEquals("name=张三, age=19；name=李四, age=20", diff.getAfterValue());
    }

    @Test
    void treeRendersHierarchicalPaths() {
        UiAuditBean before = new UiAuditBean();

        UiAuditBean after = new UiAuditBean();
        after.setOrg(List.of(node("总部",
                node("研发中心", node("后端组")),
                node("市场中心"))));

        AuditUtil.FieldDiff diff = onlyDiff(before, after);

        assertEquals("", diff.getBeforeValue());
        assertEquals("总部 / 研发中心 / 后端组；总部 / 市场中心", diff.getAfterValue());
    }

    @Test
    void scalarKeepsExistingBehaviour() {
        UiAuditBean before = new UiAuditBean();
        before.setName("张三");
        UiAuditBean after = new UiAuditBean();
        after.setName("李四");

        AuditUtil.FieldDiff diff = onlyDiff(before, after);

        assertEquals("张三", diff.getBeforeValue());
        assertEquals("李四", diff.getAfterValue());
    }

    private static AuditUtil.FieldDiff onlyDiff(UiAuditBean before, UiAuditBean after) {
        List<AuditUtil.FieldDiff> diffs = AuditUtil.compare(before, after);
        assertEquals(1, diffs.size());
        return diffs.get(0);
    }

    private static Map<String, Object> row(Object... kv) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            map.put((String) kv[i], kv[i + 1]);
        }
        return map;
    }

    private static Map<String, Object> node(String name, Map<String, Object>... children) {
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("name", name);
        if (children.length > 0) {
            node.put("children", List.of(children));
        }
        return node;
    }

    /** 审计快照：字段按业务域声明展示形态 */
    public static class UiAuditBean implements Audit {

        @AuditDescription(label = "姓名")
        private String name;

        @AuditDescription(label = "角色", kind = AuditValueKind.MULTI_SELECT)
        private List<String> roles;

        @AuditDescription(label = "部门", kind = AuditValueKind.MULTI_SELECT, itemLabelField = "name")
        private List<Map<String, Object>> departments;

        @AuditDescription(label = "明细", kind = AuditValueKind.TABLE)
        private List<Map<String, Object>> details;

        @AuditDescription(label = "组织", kind = AuditValueKind.TREE, itemLabelField = "name")
        private List<Map<String, Object>> org;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public List<String> getRoles() {
            return roles;
        }

        public void setRoles(List<String> roles) {
            this.roles = roles;
        }

        public List<Map<String, Object>> getDepartments() {
            return departments;
        }

        public void setDepartments(List<Map<String, Object>> departments) {
            this.departments = departments;
        }

        public List<Map<String, Object>> getDetails() {
            return details;
        }

        public void setDetails(List<Map<String, Object>> details) {
            this.details = details;
        }

        public List<Map<String, Object>> getOrg() {
            return org;
        }

        public void setOrg(List<Map<String, Object>> org) {
            this.org = org;
        }
    }
}
