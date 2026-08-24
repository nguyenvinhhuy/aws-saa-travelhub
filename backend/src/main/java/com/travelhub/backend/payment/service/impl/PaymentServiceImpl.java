package com.travelhub.backend.payment.service.impl;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.travelhub.backend.booking.domain.Booking;
import com.travelhub.backend.booking.domain.BookingStatus;
import com.travelhub.backend.booking.service.BookingService;
import com.travelhub.backend.common.exception.ConflictException;
import com.travelhub.backend.common.exception.ResourceNotFoundException;
import com.travelhub.backend.payment.domain.IdempotencyKey;
import com.travelhub.backend.payment.domain.Payment;
import com.travelhub.backend.payment.domain.PaymentStatus;
import com.travelhub.backend.payment.dto.response.PaymentResponse;
import com.travelhub.backend.payment.mapper.PaymentMapper;
import com.travelhub.backend.payment.repository.IdempotencyKeyRepository;
import com.travelhub.backend.payment.repository.PaymentRepository;
import com.travelhub.backend.payment.service.PaymentService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final PaymentMapper paymentMapper;
    private final BookingService bookingService;

    @Override
    @Transactional
    public PaymentResponse payForBooking(Long bookingId, Long userId, boolean isAdmin, String idempotencyKey) {
        Optional<IdempotencyKey> existingKey =
                idempotencyKeyRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
        if (existingKey.isPresent()) {
            return paymentMapper.toResponse(getPaymentEntityOrThrow(existingKey.get().getPaymentId()));
        }

        Booking booking = bookingService.getBookingEntityOrThrow(bookingId, userId, isAdmin);
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ConflictException(
                    "Booking is not payable, id=" + bookingId + ", status=" + booking.getStatus());
        }

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setAmount(booking.getTotalPrice());
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setProvider("SIMULATED");
        payment.setTransactionRef(UUID.randomUUID().toString());
        payment.setPaidAt(Instant.now());
        payment = paymentRepository.save(payment);

        bookingService.confirmBooking(bookingId);
        idempotencyKeyRepository.save(new IdempotencyKey(userId, idempotencyKey, payment.getId()));

        return paymentMapper.toResponse(payment);
    }

    @Override
    public PaymentResponse getPayment(Long id, Long currentUserId, boolean isAdmin) {
        Payment payment = getPaymentEntityOrThrow(id);
        bookingService.getBookingEntityOrThrow(payment.getBooking().getId(), currentUserId, isAdmin);
        return paymentMapper.toResponse(payment);
    }

    private Payment getPaymentEntityOrThrow(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found, id=" + id));
    }
}
