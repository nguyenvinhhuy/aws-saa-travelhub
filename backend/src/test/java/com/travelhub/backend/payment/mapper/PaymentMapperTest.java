package com.travelhub.backend.payment.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.travelhub.backend.booking.domain.Booking;
import com.travelhub.backend.payment.domain.Payment;
import com.travelhub.backend.payment.domain.PaymentStatus;
import com.travelhub.backend.payment.dto.response.PaymentResponse;

class PaymentMapperTest {

    private final PaymentMapper mapper = new PaymentMapperImpl();

    @Test
    void toResponse_flattensBookingId() {
        Booking booking = new Booking();
        booking.setId(10L);

        Payment payment = new Payment();
        payment.setId(5L);
        payment.setBooking(booking);
        payment.setAmount(BigDecimal.valueOf(200));
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setProvider("SIMULATED");
        payment.setTransactionRef("ref-123");
        payment.setPaidAt(Instant.parse("2026-01-01T00:00:00Z"));

        PaymentResponse response = mapper.toResponse(payment);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.bookingId()).isEqualTo(10L);
        assertThat(response.amount()).isEqualByComparingTo(BigDecimal.valueOf(200));
        assertThat(response.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(response.provider()).isEqualTo("SIMULATED");
        assertThat(response.transactionRef()).isEqualTo("ref-123");
        assertThat(response.paidAt()).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
    }
}
