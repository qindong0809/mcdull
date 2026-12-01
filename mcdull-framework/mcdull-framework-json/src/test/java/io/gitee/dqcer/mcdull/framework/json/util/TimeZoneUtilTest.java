package io.gitee.dqcer.mcdull.framework.json.util;

import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimeZoneUtilTest {

    @BeforeEach
    void setUp() {
        UserContextHolder.setDefaultSession();
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clearSession();
    }

    @Test
    void serializesDateWithExplicitTimezone() {
        Date date = new Date(1_700_000_000_000L);
        String result = TimeZoneUtil.serializeDate(
                date, TimeZoneUtil.DATE_TIME_FORMAT, Locale.ENGLISH, "Asia/Shanghai", true, false);
        assertTrue(result.contains("+08:00"), "上海时区应带 +08:00 偏移");
    }

    @Test
    void serializesDateWithOffsetZone() {
        Date date = new Date(1_700_000_000_000L);
        String result = TimeZoneUtil.serializeDate(
                date, TimeZoneUtil.DATE_TIME_FORMAT, Locale.ENGLISH, "-05:00", false, true);
        assertTrue(!result.contains("("), "splicingTimezone=false 时不应拼接时区偏移");
        assertEquals("yyyy-MM-dd HH:mm:ss", TimeZoneUtil.DATE_TIME_FORMAT);
    }

    @Test
    void dateFormatConstantsAreStable() {
        assertEquals("yyyy-MM-dd HH:mm:ss", TimeZoneUtil.DATE_TIME_FORMAT);
        assertEquals("yyyy-MM-dd HH:mm", TimeZoneUtil.DATE_TIME_FORMAT_WITHOUT_SECOND);
    }
}
