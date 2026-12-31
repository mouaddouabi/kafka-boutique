package dev.boutique.order;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final OutboxMessageRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;

    public OrderService(OrderRepository orders, OutboxMessageRepository outbox, KafkaTemplate<String, String> kafka, JsonMapper json) {
        this.orders = orders;
        this.outbox = outbox;
        this.kafka = kafka;
        this.json = json;
    }

    @Transactional
    public Order place(String productId, int quantity) {
        Order order = orders.save(new Order(UUID.randomUUID().toString(), productId, quantity));
        OrderPlaced event = new OrderPlaced(UUID.randomUUID().toString(), order.getId(), productId, quantity);
        outbox.save(new OutboxMessage(Topics.ORDERS, order.getId(), json.writeValueAsString(event)));
        return order;
    }

    @Scheduled(fixedDelay = 500)
    @Transactional
    public void publishPending() throws Exception {
        for (OutboxMessage m : outbox.findTop100BySentAtIsNullOrderById()) {
            kafka.send(m.getTopic(), m.getMessageKey(), m.getPayload()).get(10, TimeUnit.SECONDS);
            m.markSent();
        }
    }
}
