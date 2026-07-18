package com.example.dalyda_backend_stockmanager.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@ConditionalOnProperty(name = "kafka.enabled", havingValue = "true", matchIfMissing = false)
public class KafkaTopicConfig {

    @Bean public NewTopic salesTopic()   { return TopicBuilder.name(KafkaEventPublisher.TOPIC_SALES).partitions(1).replicas(1).build(); }
    @Bean public NewTopic stockTopic()   { return TopicBuilder.name(KafkaEventPublisher.TOPIC_STOCK).partitions(1).replicas(1).build(); }
    @Bean public NewTopic usersTopic()   { return TopicBuilder.name(KafkaEventPublisher.TOPIC_USERS).partitions(1).replicas(1).build(); }
    @Bean public NewTopic debtTopic()    { return TopicBuilder.name(KafkaEventPublisher.TOPIC_DEBT).partitions(1).replicas(1).build(); }
    @Bean public NewTopic advanceTopic() { return TopicBuilder.name(KafkaEventPublisher.TOPIC_ADVANCE).partitions(1).replicas(1).build(); }
    @Bean public NewTopic tillTopic()    { return TopicBuilder.name(KafkaEventPublisher.TOPIC_TILL).partitions(1).replicas(1).build(); }
}
