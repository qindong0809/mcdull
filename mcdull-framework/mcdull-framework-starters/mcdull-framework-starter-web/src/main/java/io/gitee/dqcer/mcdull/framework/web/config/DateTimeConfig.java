package io.gitee.dqcer.mcdull.framework.web.config;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import io.gitee.dqcer.mcdull.framework.base.storage.UnifySession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.convert.converter.Converter;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * 日期转换配置，全局统一
 *
 * @author dqcer
 * @since 2022/10/04
 */
@Configuration
public class DateTimeConfig {

    private static final String DATE_FORMAT = "yyyy-MM-dd";
    private static final String DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss";
    private static final String TIME_FORMAT = "HH:mm:ss";

    @Bean
    @Primary
    public Jackson2ObjectMapperBuilderCustomizer jackson2ObjectMapperBuilderCustomizer() {
        return builder -> builder.serializerByType(LocalDateTime.class, new DynamicLocalDateTimeSerializer())
                .serializerByType(LocalDate.class, new LocalDateSerializer(DateTimeFormatter.ofPattern(DATE_FORMAT)))
                .serializerByType(LocalTime.class, new LocalTimeSerializer(DateTimeFormatter.ofPattern(TIME_FORMAT)))
                .deserializerByType(LocalDateTime.class, new LocalDateTimeDeserializer(DateTimeFormatter.ofPattern(DATETIME_FORMAT)))
                .deserializerByType(LocalDate.class, new LocalDateDeserializer(DateTimeFormatter.ofPattern(DATE_FORMAT)))
                .deserializerByType(LocalTime.class, new LocalTimeDeserializer(DateTimeFormatter.ofPattern(TIME_FORMAT)));
    }

    /**
     * 优先使用会话中的个人设置格式化 LocalDateTime；无会话或格式为空时回退全局默认格式。
     * LocalDateTime 本身不带时区，此处只按用户时区附加偏移标识，不做时刻平移。
     */
    public static class DynamicLocalDateTimeSerializer extends JsonSerializer<LocalDateTime> {

        @Override
        public void serialize(LocalDateTime value, JsonGenerator generator, SerializerProvider provider) throws IOException {
            UnifySession session = UserContextHolder.getSession();
            String pattern = DATETIME_FORMAT;
            String zoneIdStr = null;
            Boolean appendTimezoneStyle = false;
            if (session != null) {
                if (StrUtil.isNotBlank(session.getDateFormat())) {
                    pattern = session.getDateFormat();
                }
                zoneIdStr = session.getZoneIdStr();
                appendTimezoneStyle = session.getAppendTimezoneStyle();
            }
            try {
                String result = value.format(DateTimeFormatter.ofPattern(pattern));
                if (Boolean.TRUE.equals(appendTimezoneStyle) && StrUtil.isNotBlank(zoneIdStr)) {
                    ZoneId zoneId = ZoneId.of(zoneIdStr);
                    ZoneOffset offset = zoneId.getRules().getOffset(value.atZone(zoneId).toInstant());
                    String offsetId = offset.getId();
                    if ("Z".equals(offsetId)) {
                        offsetId = "+00:00";
                    }
                    result = result + "(" + offsetId + ")";
                }
                generator.writeString(result);
            } catch (DateTimeException e) {
                generator.writeString(value.toString());
            }
        }
    }

    @Component
    public static class LocalDateConverter implements Converter<String, LocalDate> {
        @Override
        public LocalDate convert(@NonNull String source) {
            return LocalDate.parse(source, DateTimeFormatter.ofPattern(DATE_FORMAT));
        }
    }

    @Component
    public static class LocalDateTimeConverter implements Converter<String, LocalDateTime> {
        @Override
        public LocalDateTime convert(@NonNull String source) {
            return LocalDateTime.parse(source, DateTimeFormatter.ofPattern(DATETIME_FORMAT));
        }
    }

}
