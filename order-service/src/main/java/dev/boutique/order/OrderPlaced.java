package dev.boutique.order;

/** Fait publié sur le topic "orders". Le eventId est unique par événement, il sert à dédoublonner. */
public record OrderPlaced(String eventId, String orderId, String productId, int quantity) {}
