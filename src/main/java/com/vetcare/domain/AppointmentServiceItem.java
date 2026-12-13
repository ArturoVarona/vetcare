package com.vetcare.domain;

import java.math.BigDecimal;

public record AppointmentServiceItem(
        long serviceId,
        String serviceName,
        int quantity,
        BigDecimal unitPrice) {

    public AppointmentServiceItem {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Cantidad invalida");
        }

        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException("Precio invalido");
        }
    }

    public BigDecimal subtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}