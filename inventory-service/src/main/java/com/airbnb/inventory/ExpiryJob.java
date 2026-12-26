package com.airbnb.inventory;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ExpiryJob {
  private final JdbcTemplate db;
  private final InventoryWorkflow workflow;

  public ExpiryJob(JdbcTemplate db, InventoryWorkflow workflow) {
    this.db = db;
    this.workflow = workflow;
  }

  @Scheduled(fixedDelay = 5000)
  public void run() {
    for (Long id :
        db.queryForList(
            "SELECT booking_id FROM reservation WHERE status='HELD' AND expires_at<=now() ORDER BY"
                + " expires_at LIMIT 100",
            Long.class)) workflow.expire(id);
  }
}
