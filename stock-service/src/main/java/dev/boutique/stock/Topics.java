package dev.boutique.stock;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class Topics {

    public static final String ORDERS = "orders";
    public static final String STOCK_EVENTS = "stock-events";
    public static final String ORDERS_DLT = "orders-dlt";

    @Bean
    NewTopic orders() {
        return TopicBuilder.name(ORDERS).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic stockEvents() {
        return TopicBuilder.name(STOCK_EVENTS).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic ordersDlt() {
        return TopicBuilder.name(ORDERS_DLT).partitions(3).replicas(1).build();
    }
}
