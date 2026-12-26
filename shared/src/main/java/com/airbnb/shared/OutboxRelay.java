package com.airbnb.shared;

import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.messaging", havingValue = "true")
public class OutboxRelay {
  private final JdbcTemplate db;
  private final KafkaTemplate<String, String> kafka;

  public OutboxRelay(JdbcTemplate db, KafkaTemplate<String, String> kafka) {
    this.db = db;
    this.kafka = kafka;
  }

  @Scheduled(fixedDelay = 500)
  @Transactional
  public void publish() throws Exception {
    // Serialize relays across replicas, preserving command order even after a retry.
    db.queryForObject("SELECT id FROM publisher_lock WHERE id=1 FOR UPDATE", Integer.class);
    for (var row :
        db.queryForList(
            "SELECT seq,topic,aggregate_key,payload FROM outbox WHERE sent=false ORDER BY seq LIMIT"
                + " 20")) {
      kafka
          .send(
              (String) row.get("topic"),
              (String) row.get("aggregate_key"),
              (String) row.get("payload"))
          .get(15, TimeUnit.SECONDS);
      db.update("UPDATE outbox SET sent=true WHERE seq=?", row.get("seq"));
    }
  }
}
