package com.travelhub.backend.payment.service;

import com.travelhub.backend.payment.dto.response.PaymentResponse;

public interface PaymentService {

    /**
     * Pays for a pending booking, confirming it. Safe to retry with the same idempotency key.
     *
     * @param bookingId booking id
     * @param userId id of the user making the payment
     * @param isAdmin whether the requester is an admin
     * @param idempotencyKey client-supplied key identifying this payment attempt
     * @return the created payment, or the one from a prior attempt with the same key
     */
    PaymentResponse payForBooking(Long bookingId, Long userId, boolean isAdmin, String idempotencyKey);

    /**
     * Fetches a payment, only visible to its booking's owner or an admin.
     *
     * @param id payment id
     * @param currentUserId id of the user making the request
     * @param isAdmin whether the requester is an admin
     * @return the payment
     */
    PaymentResponse getPayment(Long id, Long currentUserId, boolean isAdmin);
}
