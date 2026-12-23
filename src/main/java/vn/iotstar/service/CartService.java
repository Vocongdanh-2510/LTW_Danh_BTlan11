package vn.iotstar.service;

import vn.iotstar.dto.CartSummaryDTO;

public interface CartService {
    CartSummaryDTO getCart(Long userId);
    CartSummaryDTO addItem(Long userId, Long productId, int quantity);
    CartSummaryDTO updateQuantity(Long userId, Long productId, int quantity);
    CartSummaryDTO removeItem(Long userId, Long productId);
    void clearCart(Long userId);
    int getTotalQuantity(Long userId);
}
