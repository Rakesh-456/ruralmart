package com.ruralmart.service;

import com.ruralmart.dto.OrderRequest;
import com.ruralmart.enums.OrderStatus;
import com.ruralmart.response.OrderResponse;

import java.util.List;

public interface OrderService {

    OrderResponse createOrder(OrderRequest request);

    OrderResponse getOrderById(Long orderId);

    List<OrderResponse> getMyOrders();

    OrderResponse confirmUpiPayment(Long orderId);

    OrderResponse cancelOrder(Long orderId);

    OrderResponse updateOrderStatus(
            Long orderId,
            OrderStatus status);
}