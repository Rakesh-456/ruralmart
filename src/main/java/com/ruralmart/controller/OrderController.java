package com.ruralmart.controller;

import com.ruralmart.dto.OrderRequest;
import com.ruralmart.dto.OrderStatusRequest;
import com.ruralmart.response.OrderResponse;
import com.ruralmart.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /*
     * Create order
     */
    @PostMapping
    public OrderResponse createOrder(
            @Valid @RequestBody OrderRequest request) {

        return orderService.createOrder(request);
    }

    /*
     * Simulate successful UPI payment
     */
    @PostMapping("/{orderId}/payment-success")
    public OrderResponse confirmUpiPayment(
            @PathVariable Long orderId) {

        return orderService.confirmUpiPayment(orderId);
    }

    /*
     * Get single order
     */
    @GetMapping("/{orderId}")
    public OrderResponse getOrderById(
            @PathVariable Long orderId) {

        return orderService.getOrderById(orderId);
    }

    /*
     * Get customer's orders
     */
    @GetMapping("/my-orders")
    public List<OrderResponse> getMyOrders() {

        return orderService.getMyOrders();
    }

    @PostMapping("/{orderId}/cancel")
    public OrderResponse cancelOrder(
            @PathVariable Long orderId) {

        return orderService.cancelOrder(orderId);
    }

    @PatchMapping("/{orderId}/status")
    public OrderResponse updateOrderStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody OrderStatusRequest request) {

        return orderService.updateOrderStatus(
                orderId,
                request.getStatus());
    }
}