package com.ruralmart.service.impl;

import com.ruralmart.dto.CartItemRequest;
import com.ruralmart.entity.Cart;
import com.ruralmart.entity.CartItem;
import com.ruralmart.entity.Product;
import com.ruralmart.entity.User;
import com.ruralmart.repository.CartItemRepository;
import com.ruralmart.repository.CartRepository;
import com.ruralmart.repository.ProductRepository;
import com.ruralmart.repository.UserRepository;
import com.ruralmart.response.CartItemResponse;
import com.ruralmart.response.CartResponse;
import com.ruralmart.service.CartService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartServiceImpl(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductRepository productRepository,
            UserRepository userRepository) {

        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Override
    public CartResponse addItem(CartItemRequest request) {

        // 1. Get the currently logged-in user
        User user = getLoggedInUser();

        // 2. Find the user's cart
        Cart cart = cartRepository.findByUser_Id(user.getId())
                .orElseGet(() -> {
                    Cart newCart = new Cart();
                    newCart.setUser(user);
                    return cartRepository.save(newCart);
                });

        // 3. Find the product
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() ->
                        new RuntimeException("Product not found"));

        // 4. Check stock
        if (request.getQuantity() > product.getStock()) {
            throw new RuntimeException("Insufficient stock");
        }

        // 5. Check whether product is already in cart
        CartItem cartItem =
                cartItemRepository
                        .findByCart_IdAndProduct_Id(
                                cart.getId(),
                                product.getId()
                        )
                        .orElse(null);

        // 6. If product already exists, increase quantity
        if (cartItem != null) {

            int newQuantity =
                    cartItem.getQuantity() + request.getQuantity();

            if (newQuantity > product.getStock()) {
                throw new RuntimeException("Insufficient stock");
            }

            cartItem.setQuantity(newQuantity);

        } else {

            // 7. Otherwise create a new CartItem
            cartItem = new CartItem();

            cartItem.setCart(cart);
            cartItem.setProduct(product);
            cartItem.setQuantity(request.getQuantity());
        }

        // 8. Save cart item
        cartItemRepository.save(cartItem);

        // 9. Return updated cart
        return getCart();
    }

    @Override
    public CartResponse getCart() {

        // 1. Get logged-in user
        User user = getLoggedInUser();

        // 2. Find user's cart
        Cart cart = cartRepository.findByUser_Id(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Cart not found"));

        // 3. Create response
        CartResponse response = new CartResponse();

        response.setCartId(cart.getId());

        // 4. Convert CartItems into CartItemResponses
        var itemResponses = cart.getItems()
                .stream()
                .map(item -> {

                    Product product = item.getProduct();

                    CartItemResponse itemResponse =
                            new CartItemResponse();

                    itemResponse.setItemId(item.getId());
                    itemResponse.setProductId(product.getId());
                    itemResponse.setProductName(product.getName());
                    itemResponse.setPrice(product.getPrice());
                    itemResponse.setQuantity(item.getQuantity());

                    double subtotal =
                            product.getPrice() * item.getQuantity();

                    itemResponse.setSubtotal(subtotal);

                    return itemResponse;
                })
                .toList();

        response.setItems(itemResponses);

        // 5. Calculate total
        double total = itemResponses.stream()
                .mapToDouble(CartItemResponse::getSubtotal)
                .sum();

        response.setTotal(total);

        return response;
    }

    @Override
    public CartResponse updateItem(Long itemId, int quantity) {

        User user = getLoggedInUser();

        if (quantity < 1) {
            throw new RuntimeException("Quantity must be at least 1");
        }

        Cart cart = cartRepository.findByUser_Id(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Cart not found"));

        CartItem cartItem = cartItemRepository.findById(itemId)
                .orElseThrow(() ->
                        new RuntimeException("Cart item not found"));

        // Ownership check
        if (!cartItem.getCart().getId().equals(cart.getId())) {
            throw new RuntimeException(
                    "You cannot update this cart item");
        }

        Product product = cartItem.getProduct();

        // Stock check
        if (quantity > product.getStock()) {
            throw new RuntimeException("Insufficient stock");
        }

        cartItem.setQuantity(quantity);

        cartItemRepository.save(cartItem);

        return getCart();
    }

    @Override
    public void removeItem(Long itemId) {

        User user = getLoggedInUser();

        Cart cart = cartRepository.findByUser_Id(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Cart not found"));

        CartItem cartItem = cartItemRepository.findById(itemId)
                .orElseThrow(() ->
                        new RuntimeException("Cart item not found"));

        // Make sure this item belongs to the logged-in user's cart
        if (!cartItem.getCart().getId().equals(cart.getId())) {
            throw new RuntimeException("You cannot remove this cart item");
        }

        cartItemRepository.delete(cartItem);
    }

    @Override
    public void clearCart() {

        User user = getLoggedInUser();

        Cart cart = cartRepository.findByUser_Id(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Cart not found"));

        cart.getItems().clear();

        cartRepository.save(cart);
    }

    private User getLoggedInUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));
    }
}