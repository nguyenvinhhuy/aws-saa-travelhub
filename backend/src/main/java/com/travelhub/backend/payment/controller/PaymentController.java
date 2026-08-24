package com.travelhub.backend.payment.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.travelhub.backend.common.security.JwtPrincipal;
import com.travelhub.backend.payment.dto.response.PaymentResponse;
import com.travelhub.backend.payment.service.PaymentService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * Pays for a pending booking, confirming it. Safe to retry with the same Idempotency-Key.
     *
     * @param principal the authenticated user
     * @param bookingId booking id
     * @param idempotencyKey client-supplied key identifying this payment attempt
     * @return the created payment, or the one from a prior attempt with the same key
     */
    @PostMapping("/api/bookings/{bookingId}/pay")
    public ResponseEntity<PaymentResponse> payForBooking(@AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable Long bookingId, @RequestHeader("Idempotency-Key") String idempotencyKey) {
        PaymentResponse response =
                paymentService.payForBooking(bookingId, principal.userId(), principal.isAdmin(), idempotencyKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Fetches a payment by id, only visible to its booking's owner or an admin.
     *
     * @param principal the authenticated user
     * @param id payment id
     * @return the payment
     */
    @GetMapping("/api/payments/{id}")
    public PaymentResponse getPayment(@AuthenticationPrincipal JwtPrincipal principal, @PathVariable Long id) {
        return paymentService.getPayment(id, principal.userId(), principal.isAdmin());
    }
}
