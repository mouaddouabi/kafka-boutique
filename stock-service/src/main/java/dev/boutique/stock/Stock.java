package dev.boutique.stock;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

@Entity
public class Stock {

    @Id
    private String productId;
    private int available;
    /** Verrou optimiste : deux partitions peuvent toucher le même produit en même temps. */
    @Version
    private long version;

    protected Stock() {}

    public Stock(String productId, int available) {
        this.productId = productId;
        this.available = available;
    }

    public String getProductId() { return productId; }
    public int getAvailable() { return available; }

    /** Retire la quantité et renvoie true, ou ne touche à rien et renvoie false. */
    public boolean tryReserve(int quantity) {
        if (quantity > available) return false;
        available -= quantity;
        return true;
    }
}
