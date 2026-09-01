package cn.iocoder.yudao.module.sw.framework.jackson;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class LocalDateTimeFlexDeserializer extends JsonDeserializer<LocalDateTime> {

    private static final DateTimeFormatter[] FMT = new DateTimeFormatter[]{
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-M-d H:m:s"),
            DateTimeFormatter.ISO_LOCAL_DATE_TIME
    };

    @Override
    public LocalDateTime deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        if (p.currentToken() == JsonToken.VALUE_NUMBER_INT) {
            long ms = p.getLongValue();
            if (ms <= 0) return null;
            return LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault());
        }
        String text = p.getValueAsString();
        if (text == null) return null;
        String s = text.trim();
        if (s.isEmpty() || "-".equals(s)) return null;
        s = s.replace('T', ' ');
        for (DateTimeFormatter f : FMT) {
            try {
                return LocalDateTime.parse(s, f);
            } catch (Exception ignore) {}
        }
        try {
            return LocalDateTime.parse(s + " 00:00:00", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (Exception ignore) {}
        return null;
    }
}
