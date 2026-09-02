package com.ruralmart.service;

import com.ruralmart.dto.CartItemRequest;
import com.ruralmart.response.CartResponse;

public interface CartService {

    CartResponse addItem(CartItemRequest request);

    CartResponse getCart();

    CartResponse updateItem(Long itemId, int quantity);

    void removeItem(Long itemId);

    void clearCart();
}