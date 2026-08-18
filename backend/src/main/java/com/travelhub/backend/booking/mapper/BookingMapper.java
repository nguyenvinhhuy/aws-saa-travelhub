package com.travelhub.backend.booking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.travelhub.backend.booking.domain.Booking;
import com.travelhub.backend.booking.dto.response.BookingResponse;

@Mapper(componentModel = "spring")
public interface BookingMapper {

    /**
     * Converts a booking entity into its API response representation.
     *
     * @param booking the booking entity
     * @return the response DTO
     */
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "tourId", source = "tour.id")
    @Mapping(target = "tourName", source = "tour.name")
    BookingResponse toResponse(Booking booking);
}
