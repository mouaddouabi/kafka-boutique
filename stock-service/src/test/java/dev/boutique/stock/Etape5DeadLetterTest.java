package dev.boutique.stock;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class Etape5DeadLetterTest extends KafkaTestBase {

    @Autowired StockRepository stocks;

    @Test
    void un_message_illisible_part_en_dlt_et_ne_bloque_pas_la_suite() {
        stocks.save(new Stock("webcam", 10));
        String key = UUID.randomUUID().toString();
        String valid = json.writeValueAsString(new OrderPlaced(UUID.randomUUID().toString(), key, "webcam", 1));

        kafka.send(Topics.ORDERS, key, "{pas du json");
        kafka.send(Topics.ORDERS, key, valid); // même clé, donc même partition, juste derrière

        var dead = read(Topics.ORDERS_DLT, key, Duration.ofSeconds(8));
        assertThat(dead).hasSize(1);
        assertThat(dead.get(0).value()).isEqualTo("{pas du json");
        assertThat(read(Topics.STOCK_EVENTS, key, Duration.ofSeconds(4))).hasSize(1);
    }

    @Test
    void une_quantite_invalide_part_en_dlt() {
        String key = UUID.randomUUID().toString();
        kafka.send(Topics.ORDERS, key, json.writeValueAsString(
                new OrderPlaced(UUID.randomUUID().toString(), key, "webcam", 0)));

        assertThat(read(Topics.ORDERS_DLT, key, Duration.ofSeconds(8))).hasSize(1);
        assertThat(read(Topics.STOCK_EVENTS, key, Duration.ofSeconds(2))).isEmpty();
    }
}
