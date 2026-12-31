package dev.boutique.order;

import jakarta.transaction.Transactional;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class StockEventsListener {

    private final OrderRepository orders;

    public StockEventsListener(OrderRepository orders) {
        this.orders = orders;
    }

    @KafkaListener(topics = Topics.STOCK_EVENTS)
    @Transactional
    public void listen(StockResult event) {
        orders.findById(event.orderId())
                .ifPresent(order -> order.setStatus(event.reserved() ? Order.Status.CONFIRMED: Order.Status.REJECTED));
    }

}
