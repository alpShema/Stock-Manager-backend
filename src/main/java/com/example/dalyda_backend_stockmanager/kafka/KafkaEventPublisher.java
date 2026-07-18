package com.example.dalyda_backend_stockmanager.kafka;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class KafkaEventPublisher {

    public static final String TOPIC_SALES   = "dalyda.sales";
    public static final String TOPIC_STOCK   = "dalyda.stock";
    public static final String TOPIC_USERS   = "dalyda.users";
    public static final String TOPIC_DEBT    = "dalyda.debt";
    public static final String TOPIC_ADVANCE = "dalyda.advance";
    public static final String TOPIC_TILL    = "dalyda.till";

    @Autowired(required = false)
    private KafkaTemplate<String, Object> kafkaTemplate;

    public void publish(String topic, KafkaEvent event) {
        if (kafkaTemplate == null) {
            log.debug("Kafka not available — skipping event: topic={} type={}", topic, event.getEventType());
            return;
        }
        try {
            kafkaTemplate.send(topic, event.getEntityId(), event);
            log.debug("Kafka event published → topic={} type={} entity={}",
                    topic, event.getEventType(), event.getEntityId());
        } catch (Exception e) {
            log.warn("Failed to publish Kafka event to topic {}: {}", topic, e.getMessage());
        }
    }
}
