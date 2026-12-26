package com.airbnb.shared;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@ConditionalOnProperty(name = "app.messaging", havingValue = "true")
public class KafkaConfig {
  @Bean
  KafkaAdmin.NewTopics topics() {
    return new KafkaAdmin.NewTopics(
        TopicBuilder.name(PaymentEvent.COMMANDS).partitions(3).replicas(1).build(),
        TopicBuilder.name(PaymentEvent.RESULTS).partitions(3).replicas(1).build(),
        TopicBuilder.name(RoomEvent.TOPIC).partitions(3).replicas(1).build(),
        TopicBuilder.name(Event.COMMANDS).partitions(3).replicas(1).build(),
        TopicBuilder.name(Event.RESULTS).partitions(3).replicas(1).build());
  }

  // Do not discard failed business events: retry the partition and alert/recover manually.
  @Bean
  DefaultErrorHandler errorHandler() {
    return new DefaultErrorHandler(new FixedBackOff(2000, FixedBackOff.UNLIMITED_ATTEMPTS));
  }
}
