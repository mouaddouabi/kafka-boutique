package dev.boutique.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

class Etape6OutboxTest extends KafkaTestBase {

    @Autowired OrderService service;
    @Autowired OrderRepository orders;
    @Autowired TransactionTemplate tx;

    @Test
    void une_transaction_annulee_ne_publie_rien() {
        String orderId = tx.execute(status -> {
            Order order = service.place("clavier", 1);
            status.setRollbackOnly();
            return order.getId();
        });

        assertThat(orders.findById(orderId)).isEmpty();
        assertThat(read(Topics.ORDERS, orderId, Duration.ofSeconds(6)))
                .as("événement fantôme : la commande n'existe pas en base").isEmpty();
    }

    @Test
    void une_transaction_validee_publie_une_seule_fois() {
        Order order = service.place("clavier", 1);
        assertThat(read(Topics.ORDERS, order.getId(), Duration.ofSeconds(6))).hasSize(1);
    }
}
