package io.gitee.dqcer.mcdull.common.audit;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuditUtilTest {

    @Test
    void compareStrFormatsChangedFieldsBySortOrder() {
        Date base = DateUtil.parse("2023-11-08 13:59:00", DatePattern.NORM_DATETIME_PATTERN);
        Bean before = new Bean();
        before.setAge(18);
        before.setSex("男");
        before.setCreatedTime(base);

        Bean after = new Bean();
        after.setName("张三三");
        after.setAge(20);
        after.setSex("女");
        after.setCreatedTime(DateUtil.offsetDay(base, 1));

        String result = AuditUtil.compareStr(before, after);

        assertEquals("用户信息<创建时间:\"2023-11-08 13:59:00\"更新为\"2023-11-09 13:59:00\", "
                        + "性别:\"男\"更新为\"女\", 年龄:\"18\"更新为\"20\", 姓名:\"\"更新为\"张三三\">",
                result);
    }

    @Test
    void compareReturnsChangedFieldsOnly() {
        Bean before = new Bean();
        before.setName("张三");
        before.setAge(18);
        before.setSex("男");

        Bean after = new Bean();
        after.setName("张三");
        after.setAge(20);
        after.setSex("男");

        List<AuditUtil.FieldDiff> diffs = AuditUtil.compare(before, after);

        assertEquals(1, diffs.size());
        assertEquals("年龄", diffs.get(0).getFieldName());
        assertEquals("18", diffs.get(0).getBeforeValue());
        assertEquals("20", diffs.get(0).getAfterValue());
    }

    @Test
    void compareListsAllAnnotatedFieldsSortedBySortOrder() {
        Bean bean = new Bean();
        bean.setName("张三");
        bean.setAge(18);
        bean.setSex("男");

        List<AuditUtil.FieldDiff> diffs = AuditUtil.compare(bean);

        assertEquals(4, diffs.size());
        assertEquals("年龄", diffs.get(2).getFieldName());
        assertEquals("姓名", diffs.get(3).getFieldName());
    }

    @Test
    void compareStrFormatsAddedFieldsWithAfterValue() {
        Bean added = new Bean();
        added.setName("张三");
        added.setAge(18);

        String result = AuditUtil.compareStr(AuditUtil.compare(added), false);

        assertTrue(result.contains("年龄: '18'"));
        assertTrue(result.contains("姓名: '张三'"));
        assertTrue(!result.contains("null"));
    }

    public static class Bean implements Audit {

        @Override
        public String prefix() {
            return "用户信息";
        }

        @Override
        public String[] tagCharacter() {
            return new String[]{"<", ">"};
        }

        @AuditDescription(label = "姓名", sort = 2)
        private String name;

        @AuditDescription(label = "年龄", sort = 1)
        private Integer age;

        @AuditDescription(label = "性别")
        private String sex;

        @AuditDescription(label = "创建时间")
        private Date createdTime;

        public Date getCreatedTime() {
            return createdTime;
        }

        public void setCreatedTime(Date createdTime) {
            this.createdTime = createdTime;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Integer getAge() {
            return age;
        }

        public void setAge(Integer age) {
            this.age = age;
        }

        public String getSex() {
            return sex;
        }

        public void setSex(String sex) {
            this.sex = sex;
        }
    }
}
