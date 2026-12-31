package dev.boutique.stock;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrdersListener {

    private final StockService service;

    public OrdersListener(StockService service) {
        this.service = service;
    }

    @KafkaListener(topics = Topics.ORDERS)
    public void listen(OrderPlaced event) throws Exception {
        service.reserve(event);
    }
}
