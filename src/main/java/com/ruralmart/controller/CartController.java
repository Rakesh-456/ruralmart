package com.ruralmart.controller;

import com.ruralmart.dto.CartItemRequest;
import com.ruralmart.response.CartResponse;
import com.ruralmart.service.CartService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @PostMapping("/items")
    public CartResponse addItem(
            @Valid @RequestBody CartItemRequest request) {

        return cartService.addItem(request);
    }

    @GetMapping
    public CartResponse getCart() {

        return cartService.getCart();
    }

    @PutMapping("/items/{itemId}")
    public CartResponse updateItem(
            @PathVariable Long itemId,
            @RequestParam int quantity) {

        return cartService.updateItem(itemId, quantity);
    }

    @DeleteMapping("/items/{itemId}")
    public String removeItem(
            @PathVariable Long itemId) {

        cartService.removeItem(itemId);

        return "Cart item removed successfully";
    }

    @DeleteMapping
    public String clearCart() {

        cartService.clearCart();

        return "Cart cleared successfully";
    }
}