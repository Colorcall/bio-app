package cn.iocoder.yudao.framework.common.util.json.databind;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimestampLocalDateTimeDeserializerTest {

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();
        module.addDeserializer(LocalDateTime.class, TimestampLocalDateTimeDeserializer.INSTANCE);
        objectMapper.registerModule(module);
    }

    @Test
    void shouldDeserializeMillisecondTimestamp() throws Exception {
        long timestamp = 1_788_486_055_000L;
        LocalDateTime expected = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault());

        assertEquals(expected, objectMapper.readValue(String.valueOf(timestamp), LocalDateTime.class));
    }

    @Test
    void shouldDeserializeCommonDateTimeText() throws Exception {
        assertEquals(LocalDateTime.of(2026, 9, 4, 13, 14, 15),
                objectMapper.readValue("\"2026-09-04 13:14:15\"", LocalDateTime.class));
    }

    @Test
    void shouldDeserializeDateTextAtStartOfDay() throws Exception {
        assertEquals(LocalDateTime.of(2026, 9, 4, 0, 0),
                objectMapper.readValue("\"2026-09-04\"", LocalDateTime.class));
    }

    @Test
    void shouldDeserializeIsoOffsetDateTime() throws Exception {
        OffsetDateTime source = OffsetDateTime.parse("2026-09-04T05:14:15Z");
        LocalDateTime expected = source.atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();

        assertEquals(expected,
                objectMapper.readValue("\"2026-09-04T05:14:15Z\"", LocalDateTime.class));
    }

}
