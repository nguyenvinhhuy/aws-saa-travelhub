package com.travelhub.backend.payment.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

import com.travelhub.backend.payment.domain.PaymentStatus;

public record PaymentResponse(
        Long id,
        Long bookingId,
        BigDecimal amount,
        PaymentStatus status,
        String provider,
        String transactionRef,
        Instant paidAt) {
}
