package com.ruralmart.service.impl;

import com.ruralmart.dto.OrderRequest;
import com.ruralmart.entity.Cart;
import com.ruralmart.entity.CartItem;
import com.ruralmart.entity.Order;
import com.ruralmart.entity.OrderItem;
import com.ruralmart.entity.Product;
import com.ruralmart.entity.User;
import com.ruralmart.enums.OrderStatus;
import com.ruralmart.enums.PaymentMethod;
import com.ruralmart.enums.PaymentStatus;
import com.ruralmart.exception.OrderCancellationException;
import com.ruralmart.exception.OrderStatusException;
import com.ruralmart.repository.CartRepository;
import com.ruralmart.repository.OrderRepository;
import com.ruralmart.repository.UserRepository;
import com.ruralmart.response.OrderItemResponse;
import com.ruralmart.response.OrderResponse;
import com.ruralmart.service.OrderService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final UserRepository userRepository;

    public OrderServiceImpl(
            OrderRepository orderRepository,
            CartRepository cartRepository,
            UserRepository userRepository) {

        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.userRepository = userRepository;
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

    @Override
    @Transactional
    public OrderResponse createOrder(OrderRequest request) {

        // 1. Get logged-in customer
        User user = getLoggedInUser();

        // 2. Find customer's cart
        Cart cart = cartRepository.findByUser_Id(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Cart not found"));

        // 3. Make sure cart is not empty
        if (cart.getItems().isEmpty()) {
            throw new RuntimeException("Cart is empty");
        }

        // 4. Check stock
        for (CartItem cartItem : cart.getItems()) {

            Product product = cartItem.getProduct();

            if (cartItem.getQuantity() > product.getStock()) {

                throw new RuntimeException(
                        "Insufficient stock for product: "
                                + product.getName());
            }
        }

        // 5. Create Order
        Order order = new Order();

        order.setUser(user);
        order.setPaymentMethod(request.getPaymentMethod());
        order.setCreatedAt(LocalDateTime.now());

        BigDecimal totalAmount = BigDecimal.ZERO;

        // 6. Convert CartItems -> OrderItems
        for (CartItem cartItem : cart.getItems()) {

            Product product = cartItem.getProduct();

            OrderItem orderItem = new OrderItem();

            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setQuantity(cartItem.getQuantity());

            // Store current product price
            orderItem.setPrice(product.getPrice());

            // Calculate subtotal
            BigDecimal subtotal =
                    product.getPrice()
                            .multiply(
                                    BigDecimal.valueOf(
                                            cartItem.getQuantity()
                                    )
                            );

            orderItem.setSubtotal(subtotal);

            order.getItems().add(orderItem);

            // Add subtotal to total
            totalAmount =
                    totalAmount.add(subtotal);
        }

        // 7. Set total amount
        order.setTotalAmount(totalAmount);

        /*
         * =========================================================
         * PAYMENT METHOD
         * =========================================================
         */

        if (request.getPaymentMethod()
                == PaymentMethod.CASH_ON_DELIVERY) {

            /*
             * COD:
             *
             * Order is confirmed immediately.
             * Payment is still pending because customer
             * pays when the order is delivered.
             */

            order.setOrderStatus(OrderStatus.CONFIRMED);

            order.setPaymentStatus(
                    PaymentStatus.PENDING
            );

            // Reduce stock
            reduceStock(cart);

            // Save order
            Order savedOrder =
                    orderRepository.save(order);

            // Clear cart
            cart.getItems().clear();

            cartRepository.save(cart);

            return mapToResponse(savedOrder);
        }

        /*
         * =========================================================
         * UPI
         * =========================================================
         */

        if (request.getPaymentMethod()
                == PaymentMethod.UPI) {

            /*
             * UPI payment has not been verified yet.
             *
             * Therefore:
             *
             * Order = PENDING
             * Payment = PENDING
             *
             * DO NOT reduce stock yet.
             * DO NOT clear cart yet.
             */

            order.setOrderStatus(OrderStatus.PENDING);

            order.setPaymentStatus(
                    PaymentStatus.PENDING
            );

            // Save pending order
            Order savedOrder =
                    orderRepository.save(order);

            return mapToResponse(savedOrder);
        }

        throw new RuntimeException(
                "Unsupported payment method");
    }

    /*
     * =============================================================
     * CONFIRM UPI PAYMENT
     * =============================================================
     *
     * This is currently a simulated payment confirmation.
     *
     * In a real application, this should only happen after
     * verification from a UPI/payment provider.
     */
    @Override
    @Transactional
    public OrderResponse confirmUpiPayment(Long orderId) {

        // 1. Get logged-in customer
        User user = getLoggedInUser();

        // 2. Find order
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new RuntimeException("Order not found"));

        // 3. Make sure order belongs to customer
        if (!order.getUser()
                .getId()
                .equals(user.getId())) {

            throw new RuntimeException(
                    "You cannot access this order");
        }

        // 4. Make sure payment method is UPI
        if (order.getPaymentMethod()
                != PaymentMethod.UPI) {

            throw new RuntimeException(
                    "This order does not use UPI");
        }

        // 5. Make sure payment is still pending
        if (order.getPaymentStatus()
                != PaymentStatus.PENDING) {

            throw new RuntimeException(
                    "Payment is already processed");
        }

        // 6. Check stock again
        for (OrderItem orderItem : order.getItems()) {

            Product product =
                    orderItem.getProduct();

            if (orderItem.getQuantity()
                    > product.getStock()) {

                throw new RuntimeException(
                        "Insufficient stock for product: "
                                + product.getName());
            }
        }

        /*
         * 7. Payment successful
         *
         * This is where a real application would first
         * verify the UPI transaction.
         */
        order.setPaymentStatus(
                PaymentStatus.PAID
        );

        order.setOrderStatus(
                OrderStatus.CONFIRMED
        );

        // 8. Reduce stock
        for (OrderItem orderItem : order.getItems()) {

            Product product =
                    orderItem.getProduct();

            product.setStock(
                    product.getStock()
                            - orderItem.getQuantity()
            );
        }

        // 9. Find cart
        Cart cart = cartRepository.findByUser_Id(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Cart not found"));

        // 10. Clear cart
        cart.getItems().clear();

        cartRepository.save(cart);

        // 11. Save updated order
        Order savedOrder =
                orderRepository.save(order);

        return mapToResponse(savedOrder);
    }

    @Override
    public OrderResponse getOrderById(Long orderId) {

        User user = getLoggedInUser();

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new RuntimeException("Order not found"));

        // Customer can only see their own order
        if (!order.getUser()
                .getId()
                .equals(user.getId())) {

            throw new RuntimeException(
                    "You cannot access this order");
        }

        return mapToResponse(order);
    }

    @Override
    public List<OrderResponse> getMyOrders() {

        User user = getLoggedInUser();

        return orderRepository
                .findByUser_IdOrderByCreatedAtDesc(
                        user.getId()
                )
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public OrderResponse cancelOrder(Long orderId) {

        // 1. Get logged-in customer
        User user = getLoggedInUser();

        // 2. Find order
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new RuntimeException("Order not found"));

        // 3. Make sure this order belongs to the customer
        if (!order.getUser().getId().equals(user.getId())) {
            throw new RuntimeException(
                    "You cannot cancel this order");
        }

        if (order.getOrderStatus() == OrderStatus.SHIPPED) {
            throw new OrderCancellationException(
                    "Shipped order cannot be cancelled");
        }

        // 4. Check whether order can be cancelled
        if (order.getOrderStatus() == OrderStatus.CANCELLED) {
            throw new OrderCancellationException(
                    "Order is already cancelled");
        }

        if (order.getOrderStatus() == OrderStatus.DELIVERED) {
            throw new OrderCancellationException(
                    "Delivered order cannot be cancelled");
        }

        // 5. Return stock
        for (OrderItem orderItem : order.getItems()) {

            Product product = orderItem.getProduct();

            product.setStock(
                    product.getStock() + orderItem.getQuantity()
            );
        }

        // 6. Change order status
        order.setOrderStatus(OrderStatus.CANCELLED);

        // 7. Save order
        Order savedOrder = orderRepository.save(order);

        // 8. Return updated order
        return mapToResponse(savedOrder);
    }

    /*
     * =============================================================
     * REDUCE STOCK
     * =============================================================
     */
    private void reduceStock(Cart cart) {

        for (CartItem cartItem : cart.getItems()) {

            Product product =
                    cartItem.getProduct();

            product.setStock(
                    product.getStock()
                            - cartItem.getQuantity()
            );
        }
    }

    /*
     * =============================================================
     * MAP ORDER -> ORDER RESPONSE
     * =============================================================
     */
    private OrderResponse mapToResponse(Order order) {

        OrderResponse response =
                new OrderResponse();

        response.setOrderId(
                order.getId()
        );

        response.setTotalAmount(
                order.getTotalAmount()
        );

        response.setOrderStatus(
                order.getOrderStatus()
        );

        response.setPaymentStatus(
                order.getPaymentStatus()
        );

        response.setPaymentMethod(
                order.getPaymentMethod()
        );

        response.setCreatedAt(
                order.getCreatedAt()
        );

        List<OrderItemResponse> items =
                order.getItems()
                        .stream()
                        .map(item -> {

                            OrderItemResponse itemResponse =
                                    new OrderItemResponse();

                            itemResponse.setItemId(
                                    item.getId()
                            );

                            itemResponse.setProductId(
                                    item.getProduct().getId()
                            );

                            itemResponse.setProductName(
                                    item.getProduct().getName()
                            );

                            itemResponse.setPrice(
                                    item.getPrice()
                            );

                            itemResponse.setQuantity(
                                    item.getQuantity()
                            );

                            itemResponse.setSubtotal(
                                    item.getSubtotal()
                            );

                            return itemResponse;
                        })
                        .toList();

        response.setItems(items);

        return response;
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(
            Long orderId,
            OrderStatus newStatus) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new RuntimeException("Order not found"));

        OrderStatus currentStatus = order.getOrderStatus();

        // Cannot modify a cancelled order
        if (currentStatus == OrderStatus.CANCELLED) {
            throw new OrderStatusException(
                    "Cancelled order status cannot be changed");
        }

        // Cannot modify a delivered order
        if (currentStatus == OrderStatus.DELIVERED) {
            throw new OrderStatusException(
                    "Delivered order status cannot be changed");
        }

        // Cancellation is handled by customer's cancel endpoint
        if (newStatus == OrderStatus.CANCELLED) {
            throw new OrderStatusException(
                    "Use the cancel order endpoint to cancel an order");
        }

        // PENDING → CONFIRMED
        if (currentStatus == OrderStatus.PENDING) {

            if (newStatus != OrderStatus.CONFIRMED) {
                throw new OrderStatusException(
                        "Pending order can only be confirmed");
            }
        }

        // CONFIRMED → SHIPPED
        else if (currentStatus == OrderStatus.CONFIRMED) {

            if (newStatus != OrderStatus.SHIPPED) {
                throw new OrderStatusException(
                        "Confirmed order can only be shipped");
            }
        }

        // SHIPPED → DELIVERED
        else if (currentStatus == OrderStatus.SHIPPED) {

            if (newStatus != OrderStatus.DELIVERED) {
                throw new OrderStatusException(
                        "Shipped order can only be delivered");
            }
        }

        order.setOrderStatus(newStatus);

        Order savedOrder = orderRepository.save(order);

        return mapToResponse(savedOrder);
    }
}