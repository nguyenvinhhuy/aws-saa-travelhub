package com.travelhub.backend.payment.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.travelhub.backend.booking.domain.Booking;
import com.travelhub.backend.booking.domain.BookingStatus;
import com.travelhub.backend.booking.service.BookingService;
import com.travelhub.backend.common.exception.ConflictException;
import com.travelhub.backend.common.exception.ForbiddenException;
import com.travelhub.backend.common.exception.ResourceNotFoundException;
import com.travelhub.backend.payment.domain.IdempotencyKey;
import com.travelhub.backend.payment.domain.Payment;
import com.travelhub.backend.payment.domain.PaymentStatus;
import com.travelhub.backend.payment.dto.response.PaymentResponse;
import com.travelhub.backend.payment.mapper.PaymentMapper;
import com.travelhub.backend.payment.repository.IdempotencyKeyRepository;
import com.travelhub.backend.payment.repository.PaymentRepository;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private IdempotencyKeyRepository idempotencyKeyRepository;
    @Mock
    private PaymentMapper paymentMapper;
    @Mock
    private BookingService bookingService;

    private PaymentServiceImpl paymentService;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentServiceImpl(
                paymentRepository, idempotencyKeyRepository, paymentMapper, bookingService);
    }

    private Booking buildBooking(Long id, BookingStatus status) {
        Booking booking = new Booking();
        booking.setId(id);
        booking.setTotalPrice(BigDecimal.valueOf(200));
        booking.setStatus(status);
        return booking;
    }

    private Payment buildPayment(Long id, Booking booking) {
        Payment payment = new Payment();
        payment.setId(id);
        payment.setBooking(booking);
        payment.setAmount(booking.getTotalPrice());
        payment.setStatus(PaymentStatus.SUCCESS);
        return payment;
    }

    @Test
    void payForBooking_existingIdempotencyKey_returnsPriorPaymentWithoutTouchingBooking() {
        Booking booking = buildBooking(10L, BookingStatus.PENDING);
        Payment existingPayment = buildPayment(5L, booking);
        IdempotencyKey key = new IdempotencyKey(1L, "idem-key", 5L);
        when(idempotencyKeyRepository.findByUserIdAndIdempotencyKey(1L, "idem-key")).thenReturn(Optional.of(key));
        when(paymentRepository.findById(5L)).thenReturn(Optional.of(existingPayment));
        PaymentResponse response = new PaymentResponse(5L, 10L, BigDecimal.valueOf(200), PaymentStatus.SUCCESS,
                "SIMULATED", "ref", null);
        when(paymentMapper.toResponse(existingPayment)).thenReturn(response);

        PaymentResponse result = paymentService.payForBooking(10L, 1L, false, "idem-key");

        assertThat(result).isEqualTo(response);
        verify(bookingService, never()).getBookingEntityOrThrow(any(), any(), anyBoolean());
        verify(bookingService, never()).confirmBooking(any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void payForBooking_pendingBooking_createsPaymentAndConfirmsBooking() {
        Booking booking = buildBooking(10L, BookingStatus.PENDING);
        when(idempotencyKeyRepository.findByUserIdAndIdempotencyKey(1L, "idem-key")).thenReturn(Optional.empty());
        when(bookingService.getBookingEntityOrThrow(10L, 1L, false)).thenReturn(booking);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(99L);
            return p;
        });
        PaymentResponse response = new PaymentResponse(99L, 10L, BigDecimal.valueOf(200), PaymentStatus.SUCCESS,
                "SIMULATED", "ref", null);
        when(paymentMapper.toResponse(any(Payment.class))).thenReturn(response);

        PaymentResponse result = paymentService.payForBooking(10L, 1L, false, "idem-key");

        assertThat(result).isEqualTo(response);
        verify(bookingService).confirmBooking(10L);

        ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(paymentCaptor.capture());
        assertThat(paymentCaptor.getValue().getAmount()).isEqualByComparingTo(BigDecimal.valueOf(200));
        assertThat(paymentCaptor.getValue().getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(paymentCaptor.getValue().getProvider()).isEqualTo("SIMULATED");
        assertThat(paymentCaptor.getValue().getTransactionRef()).isNotBlank();

        ArgumentCaptor<IdempotencyKey> keyCaptor = ArgumentCaptor.forClass(IdempotencyKey.class);
        verify(idempotencyKeyRepository).save(keyCaptor.capture());
        assertThat(keyCaptor.getValue().getUserId()).isEqualTo(1L);
        assertThat(keyCaptor.getValue().getIdempotencyKey()).isEqualTo("idem-key");
        assertThat(keyCaptor.getValue().getPaymentId()).isEqualTo(99L);
    }

    @Test
    void payForBooking_bookingNotPending_throwsConflict() {
        Booking booking = buildBooking(10L, BookingStatus.CONFIRMED);
        when(idempotencyKeyRepository.findByUserIdAndIdempotencyKey(1L, "idem-key")).thenReturn(Optional.empty());
        when(bookingService.getBookingEntityOrThrow(10L, 1L, false)).thenReturn(booking);

        assertThatThrownBy(() -> paymentService.payForBooking(10L, 1L, false, "idem-key"))
                .isInstanceOf(ConflictException.class);

        verify(paymentRepository, never()).save(any());
        verify(bookingService, never()).confirmBooking(any());
    }

    @Test
    void payForBooking_ownershipRejected_propagatesForbidden() {
        when(idempotencyKeyRepository.findByUserIdAndIdempotencyKey(1L, "idem-key")).thenReturn(Optional.empty());
        when(bookingService.getBookingEntityOrThrow(10L, 1L, false))
                .thenThrow(new ForbiddenException("Not allowed to access booking id=10"));

        assertThatThrownBy(() -> paymentService.payForBooking(10L, 1L, false, "idem-key"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void getPayment_found_delegatesOwnershipCheckToBookingService() {
        Booking booking = buildBooking(10L, BookingStatus.CONFIRMED);
        Payment payment = buildPayment(5L, booking);
        when(paymentRepository.findById(5L)).thenReturn(Optional.of(payment));
        PaymentResponse response = new PaymentResponse(5L, 10L, BigDecimal.valueOf(200), PaymentStatus.SUCCESS,
                "SIMULATED", "ref", null);
        when(paymentMapper.toResponse(payment)).thenReturn(response);

        PaymentResponse result = paymentService.getPayment(5L, 1L, false);

        assertThat(result).isEqualTo(response);
        verify(bookingService).getBookingEntityOrThrow(10L, 1L, false);
    }

    @Test
    void getPayment_notFound_throwsResourceNotFound() {
        when(paymentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.getPayment(99L, 1L, false))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getPayment_notOwner_propagatesForbiddenFromBookingService() {
        Booking booking = buildBooking(10L, BookingStatus.CONFIRMED);
        Payment payment = buildPayment(5L, booking);
        when(paymentRepository.findById(5L)).thenReturn(Optional.of(payment));
        when(bookingService.getBookingEntityOrThrow(10L, 999L, false))
                .thenThrow(new ForbiddenException("Not allowed to access booking id=10"));

        assertThatThrownBy(() -> paymentService.getPayment(5L, 999L, false)).isInstanceOf(ForbiddenException.class);
    }

    private static boolean anyBoolean() {
        return org.mockito.ArgumentMatchers.anyBoolean();
    }
}
