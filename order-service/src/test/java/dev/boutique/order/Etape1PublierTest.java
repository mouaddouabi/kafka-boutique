package dev.boutique.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class Etape1PublierTest extends KafkaTestBase {

    @Test
    void une_commande_publie_un_OrderPlaced_avec_orderId_comme_cle() throws Exception {
        String body = mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"clavier\",\"quantity\":2}"))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        String orderId = json.readTree(body).get("id").asString();

        var records = read(Topics.ORDERS, orderId, Duration.ofSeconds(6));

        assertThat(records).as("messages dans 'orders' avec la clé %s", orderId).hasSize(1);
        OrderPlaced event = json.readValue(records.get(0).value(), OrderPlaced.class);
        assertThat(event.eventId()).isNotBlank();
        assertThat(event.orderId()).isEqualTo(orderId);
        assertThat(event.productId()).isEqualTo("clavier");
        assertThat(event.quantity()).isEqualTo(2);
    }
}
