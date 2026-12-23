package io.gitee.dqcer.mcdull.ticket.core.domain;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;

import java.util.HashSet;
import java.util.Set;

/**
 * Formily JSON Schema 契约与服务端独立校验（Ticket V2.2 第 7.4/7.5 节）。
 *
 * <p>设计态与运行态共用同一份 Formily JSON Schema；服务端按创建时冻结的版本 Schema
 * 独立校验动态表单数据，不信任前端执行结果。字段编码受限，禁止非法编码。</p>
 */
public final class TicketFormSchema {

    private static final String EMPTY_SCHEMA = "{\"type\":\"object\",\"properties\":{}}";

    private TicketFormSchema() {
    }

    public static String emptySchema() {
        return EMPTY_SCHEMA;
    }

    /**
     * 校验 Schema 结构合法性（发布版本前调用）。
     */
    public static void assertValidSchema(String jsonSchema) {
        JSONObject root = parseObject(jsonSchema, "ticket.form.schema.invalid");
        JSONObject properties = root.getJSONObject("properties");
        if (properties == null) {
            throw new BusinessException("ticket.form.schema.invalid");
        }
        Set<String> codes = new HashSet<>();
        for (String code : properties.keySet()) {
            if (!code.matches("[a-zA-Z][a-zA-Z0-9_]{0,63}")) {
                throw new BusinessException("ticket.form.field.code.invalid");
            }
            codes.add(code);
            JSONObject field = properties.getJSONObject(code);
            if (field == null || !field.containsKey("type") || !field.containsKey("x-component")) {
                throw new BusinessException("ticket.form.schema.invalid");
            }
        }
        JSONArray required = root.getJSONArray("required");
        if (required != null) {
            for (int i = 0; i < required.size(); i++) {
                if (!codes.contains(required.getString(i))) {
                    throw new BusinessException("ticket.form.schema.invalid");
                }
            }
        }
    }

    /**
     * 按冻结版本 Schema 独立校验动态表单数据（必填与基础类型）。
     */
    public static void assertDataMatches(String jsonSchema, String typedDataJson) {
        JSONObject root = parseObject(jsonSchema, "ticket.form.schema.invalid");
        JSONObject data = parseObject(typedDataJson, "ticket.form.data.invalid");
        JSONObject properties = root.getJSONObject("properties");
        if (properties == null) {
            return;
        }
        Set<String> required = new HashSet<>();
        JSONArray requiredArray = root.getJSONArray("required");
        if (requiredArray != null) {
            for (int i = 0; i < requiredArray.size(); i++) {
                required.add(requiredArray.getString(i));
            }
        }
        for (String code : properties.keySet()) {
            JSONObject field = properties.getJSONObject(code);
            String type = field.getString("type");
            boolean fieldRequired = required.contains(code) || Boolean.TRUE.equals(field.getBoolean("required"));
            Object value = data.get(code);
            if (value == null || (value instanceof String s && s.isBlank())) {
                if (fieldRequired) {
                    throw new BusinessException("ticket.form.required.field.missing");
                }
                continue;
            }
            assertType(type, value);
        }
    }

    private static void assertType(String type, Object value) {
        if ("string".equals(type)) {
            if (!(value instanceof String)) {
                throw new BusinessException("ticket.form.field.type.mismatch");
            }
        } else if ("number".equals(type) || "integer".equals(type)) {
            if (!(value instanceof Number)) {
                throw new BusinessException("ticket.form.field.type.mismatch");
            }
        } else if ("boolean".equals(type)) {
            if (!(value instanceof Boolean)) {
                throw new BusinessException("ticket.form.field.type.mismatch");
            }
        } else if ("array".equals(type)) {
            if (!(value instanceof JSONArray) && !(value instanceof java.util.List)) {
                throw new BusinessException("ticket.form.field.type.mismatch");
            }
        }
    }

    private static JSONObject parseObject(String json, String errorCode) {
        if (json == null || json.isBlank() || !JSON.isValidObject(json)) {
            throw new BusinessException(errorCode);
        }
        return JSON.parseObject(json);
    }
}
