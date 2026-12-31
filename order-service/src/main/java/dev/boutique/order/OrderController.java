package dev.boutique.order;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/orders")
public class OrderController {

    public record NewOrder(String productId, int quantity) {}

    private final OrderService service;
    private final OrderRepository orders;

    public OrderController(OrderService service, OrderRepository orders) {
        this.service = service;
        this.orders = orders;
    }

    /** 202 : la commande est enregistrée, mais le stock n'a pas encore répondu. */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Order place(@RequestBody NewOrder body) {
        return service.place(body.productId(), body.quantity());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> get(@PathVariable String id) {
        return ResponseEntity.of(orders.findById(id));
    }
}
