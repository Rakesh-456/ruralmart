package com.ruralmart.dto;

import com.ruralmart.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public class OrderRequest {

    @NotNull
    private PaymentMethod paymentMethod;

    public OrderRequest() {
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
}