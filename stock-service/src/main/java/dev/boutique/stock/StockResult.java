package dev.boutique.stock;

/** Fait publié sur le topic "stock-events" : le stock est réservé, ou refusé avec une raison. */
public record StockResult(String eventId, String orderId, boolean reserved, String reason) {}
