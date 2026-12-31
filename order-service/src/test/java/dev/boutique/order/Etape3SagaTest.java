package dev.boutique.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class Etape3SagaTest extends KafkaTestBase {

    @Autowired OrderRepository orders;

    @Test
    void stock_reserve_confirme_la_commande() {
        assertStatusAfter(true, Order.Status.CONFIRMED);
    }

    @Test
    void stock_refuse_rejette_la_commande() {
        assertStatusAfter(false, Order.Status.REJECTED);
    }

    private void assertStatusAfter(boolean reserved, Order.Status expected) {
        Order order = orders.save(new Order(UUID.randomUUID().toString(), "clavier", 1));
        var result = new StockResult(UUID.randomUUID().toString(), order.getId(), reserved, null);
        kafka.send(Topics.STOCK_EVENTS, order.getId(), json.writeValueAsString(result));

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                assertThat(orders.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(expected));
    }
}
