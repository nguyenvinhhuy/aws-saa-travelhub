package com.travelhub.backend.payment.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.travelhub.backend.payment.domain.Payment;
import com.travelhub.backend.payment.dto.response.PaymentResponse;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    /**
     * Converts a payment entity into its API response representation.
     *
     * @param payment the payment entity
     * @return the response DTO
     */
    @Mapping(target = "bookingId", source = "booking.id")
    PaymentResponse toResponse(Payment payment);
}
