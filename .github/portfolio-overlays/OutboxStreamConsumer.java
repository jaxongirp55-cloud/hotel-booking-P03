package hotelbooking.notifications.internal;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

/** Redis Stream consumer with a durable event-id deduplication record. */
@Component
public class OutboxStreamConsumer {
    private final StringRedisTemplate redis;
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public OutboxStreamConsumer(StringRedisTemplate redis, JdbcTemplate jdbc, ObjectMapper json) {
        this.redis = redis;
        this.jdbc = jdbc;
        this.json = json;
    }

    @Scheduled(fixedDelayString = "${hotel.outbox.consumer-delay-ms:1500}")
    public void consume() {
        List<MapRecord<String, Object, Object>> records;
        try {
            records = redis.opsForStream().range("hotel:notifications", Range.unbounded());
        } catch (RuntimeException unavailable) {
            return;
        }
        if (records == null) return;

        for (MapRecord<String, Object, Object> record : records) {
            Map<Object, Object> values = record.getValue();
            Object eventIdValue = values.get("eventId");
            if (eventIdValue == null) continue;
            String eventId = eventIdValue.toString();

            int claimed = jdbc.update(
                    "INSERT INTO notification_deliveries(event_id,status) VALUES (?,'PROCESSING') ON CONFLICT DO NOTHING",
                    eventId);
            if (claimed == 0) {
                String current = jdbc.queryForObject(
                        "SELECT status FROM notification_deliveries WHERE event_id=?", String.class, eventId);
                if ("DELIVERED".equals(current)) continue;
                // A previous process may have died after claiming the event. Reclaim non-delivered rows.
                jdbc.update(
                        "UPDATE notification_deliveries SET status='PROCESSING',attempts=attempts+1 WHERE event_id=? AND status<>'DELIVERED'",
                        eventId);
            }

            try {
                Object payloadValue = values.get("payload");
                String payloadJson = payloadValue == null ? "{}" : payloadValue.toString();
                Map<String, Object> payload = json.readValue(payloadJson, new TypeReference<>() { });
                // In production, pass eventId as the provider's idempotency key to avoid duplicate external emails.
                String email = String.valueOf(payload.getOrDefault("email", "unknown"));
                String reservationId = String.valueOf(payload.getOrDefault("reservationId", "unknown"));
                org.slf4j.LoggerFactory.getLogger(getClass()).info(
                        "Deliver confirmation event {} to {} for reservation {}", eventId, email, reservationId);
                jdbc.update(
                        "UPDATE notification_deliveries SET status='DELIVERED',delivered_at=now(),last_error=NULL WHERE event_id=?",
                        eventId);
            } catch (Exception failure) {
                jdbc.update(
                        "UPDATE notification_deliveries SET status='FAILED',attempts=attempts+1,last_error=? WHERE event_id=?",
                        failure.getMessage(), eventId);
            }
        }
    }
}
