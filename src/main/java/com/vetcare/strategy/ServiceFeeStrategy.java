package com.vetcare.strategy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.vetcare.domain.Appointment;
import com.vetcare.domain.AppointmentServiceItem;

public class ServiceFeeStrategy implements FeeStrategy {

    private final List<AppointmentServiceItem> items;

    public ServiceFeeStrategy(List<AppointmentServiceItem> items) {
        this.items = List.copyOf(items);
    }

    @Override
    public BigDecimal calculate(Appointment appointment) {
        return items.stream()
                .map(AppointmentServiceItem::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}