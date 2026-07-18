package com.example.dalyda_backend_stockmanager.kafka;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class KafkaEvent {
    private String eventType;
    private String entityType;
    private String entityId;
    private String performedBy;
    private String description;
    private LocalDateTime occurredAt;

    public static KafkaEvent of(String eventType, String entityType, String entityId,
                                 String performedBy, String description) {
        return new KafkaEvent(eventType, entityType, entityId, performedBy, description, LocalDateTime.now());
    }
}
