package dev.boutique.stock;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class Etape2ConsommerTest extends KafkaTestBase {

    @Autowired StockRepository stocks;

    @Test
    void stock_suffisant_reserve_et_repond() {
        stocks.save(new Stock("souris", 10));
        StockResult result = order("souris", 3);

        assertThat(result.reserved()).isTrue();
        assertThat(stocks.findById("souris").orElseThrow().getAvailable()).isEqualTo(7);
    }

    @Test
    void stock_insuffisant_refuse_sans_toucher_au_stock() {
        stocks.save(new Stock("ecran", 1));
        StockResult result = order("ecran", 5);

        assertThat(result.reserved()).isFalse();
        assertThat(result.reason()).isNotBlank();
        assertThat(stocks.findById("ecran").orElseThrow().getAvailable()).isEqualTo(1);
    }

    @Test
    void produit_inconnu_refuse() {
        assertThat(order("licorne", 1).reserved()).isFalse();
    }

    private StockResult order(String productId, int quantity) {
        String orderId = UUID.randomUUID().toString();
        var event = new OrderPlaced(UUID.randomUUID().toString(), orderId, productId, quantity);
        kafka.send(Topics.ORDERS, orderId, json.writeValueAsString(event));

        var replies = read(Topics.STOCK_EVENTS, orderId, Duration.ofSeconds(8));
        assertThat(replies).as("réponse dans 'stock-events' avec la clé %s", orderId).hasSize(1);
        return json.readValue(replies.get(0).value(), StockResult.class);
    }
}
