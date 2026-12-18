package cn.iocoder.yudao.framework.common.util.json.databind;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

/**
 * 基于时间戳的 LocalDateTime 反序列化器
 *
 * @author 老五
 */
public class TimestampLocalDateTimeDeserializer extends JsonDeserializer<LocalDateTime> {

    public static final TimestampLocalDateTimeDeserializer INSTANCE = new TimestampLocalDateTimeDeserializer();

    private static final List<DateTimeFormatter> DATE_TIME_FORMATTERS = Arrays.asList(
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy/M/d H:m:s"),
            DateTimeFormatter.ofPattern("yyyy/M/d H:m")
    );

    private static final List<DateTimeFormatter> DATE_FORMATTERS = Arrays.asList(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("yyyy/M/d")
    );

    @Override
    public LocalDateTime deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        if (p.hasToken(JsonToken.VALUE_NUMBER_INT)) {
            return fromTimestamp(p.getLongValue());
        }
        if (p.hasToken(JsonToken.VALUE_STRING)) {
            String value = p.getText().trim();
            if (value.isEmpty()) {
                return null;
            }
            if (value.matches("-?\\d+")) {
                try {
                    return fromTimestamp(Long.parseLong(value));
                } catch (NumberFormatException ignored) {
                    // 继续按日期文本解析，最终返回明确的格式错误。
                }
            }
            try {
                return OffsetDateTime.parse(value, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                        .atZoneSameInstant(ZoneId.systemDefault())
                        .toLocalDateTime();
            } catch (DateTimeParseException ignored) {
                // 继续尝试不含时区的常见日期时间格式。
            }
            for (DateTimeFormatter formatter : DATE_TIME_FORMATTERS) {
                try {
                    return LocalDateTime.parse(value, formatter);
                } catch (DateTimeParseException ignored) {
                    // 尝试下一个格式。
                }
            }
            for (DateTimeFormatter formatter : DATE_FORMATTERS) {
                try {
                    return LocalDate.parse(value, formatter).atStartOfDay();
                } catch (DateTimeParseException ignored) {
                    // 尝试下一个格式。
                }
            }
            return (LocalDateTime) ctxt.handleWeirdStringValue(LocalDateTime.class, value,
                    "支持毫秒时间戳、yyyy-MM-dd HH:mm:ss、yyyy-MM-dd 和 ISO-8601 日期时间");
        }
        if (p.hasToken(JsonToken.VALUE_NULL)) {
            return null;
        }
        return (LocalDateTime) ctxt.handleUnexpectedToken(LocalDateTime.class, p);
    }

    private LocalDateTime fromTimestamp(long timestamp) {
        // 兼容常见的 10 位秒级时间戳；系统默认输出仍为 13 位毫秒时间戳。
        long epochMilli = Math.abs(timestamp) < 100_000_000_000L ? timestamp * 1000 : timestamp;
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMilli), ZoneId.systemDefault());
    }

}
