package dev.boutique.stock;

/** Copie locale du contrat reçu depuis le topic "orders". Le eventId est unique par événement, il sert à dédoublonner. */
public record OrderPlaced(String eventId, String orderId, String productId, int quantity) {}
