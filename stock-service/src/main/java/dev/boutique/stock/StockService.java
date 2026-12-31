package dev.boutique.stock;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class StockService {

    private final StockRepository stocks;
    private final ProcessedEventRepository processedEventRepository;
    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;

    public StockService(StockRepository stocks,
                        ProcessedEventRepository processedEventRepository,
                        KafkaTemplate<String, String> kafka,
                        JsonMapper json) {
        this.stocks = stocks;
        this.processedEventRepository = processedEventRepository;
        this.kafka = kafka;
        this.json = json;
    }

    @Transactional
    public void reserve(OrderPlaced event) throws Exception {
        if (event.quantity() <= 0) {
            throw new IllegalArgumentException("Quantité invalide : " + event.quantity());
        }
        if (processedEventRepository.existsById(event.eventId())) {
            return;
        }
        processedEventRepository.save(new ProcessedEvent(event.eventId()));
        // 1. Chercher le produit et tenter la réservation
        boolean reserved = stocks.findById(event.productId())
                .map(stock -> stock.tryReserve(event.quantity()))
                .orElse(false);   // produit inconnu = refusé

        // 2. Construire la réponse
        var result = new StockResult(
                UUID.randomUUID().toString(),
                event.orderId(),
                reserved,
                reserved ? null : "stock insuffisant");

        // 3. Publier la réponse
        kafka.send(Topics.STOCK_EVENTS, event.orderId(), json.writeValueAsString(result)).get(10, TimeUnit.SECONDS);

    }
}
