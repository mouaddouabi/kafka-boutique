package dev.boutique.stock;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/stock")
public class StockController {

    private final StockRepository stocks;

    public StockController(StockRepository stocks) {
        this.stocks = stocks;
    }

    @PutMapping("/{productId}/{available}")
    public Stock set(@PathVariable String productId, @PathVariable int available) {
        stocks.deleteById(productId);
        return stocks.save(new Stock(productId, available));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<Stock> get(@PathVariable String productId) {
        return ResponseEntity.of(stocks.findById(productId));
    }
}
