package dev.boutique.stock;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class Etape4IdempotenceTest extends KafkaTestBase {

    @Autowired StockRepository stocks;

    @Test
    void le_meme_evenement_livre_deux_fois_ne_reserve_qu_une_fois() {
        stocks.save(new Stock("casque", 10));
        String orderId = UUID.randomUUID().toString();
        String event = json.writeValueAsString(
                new OrderPlaced(UUID.randomUUID().toString(), orderId, "casque", 4));

        kafka.send(Topics.ORDERS, orderId, event);
        kafka.send(Topics.ORDERS, orderId, event);

        assertThat(read(Topics.STOCK_EVENTS, orderId, Duration.ofSeconds(8))).hasSize(1);
        assertThat(stocks.findById("casque").orElseThrow().getAvailable()).isEqualTo(6);
    }
}
