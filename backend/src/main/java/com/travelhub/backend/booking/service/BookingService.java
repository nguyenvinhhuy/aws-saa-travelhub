package com.travelhub.backend.booking.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.travelhub.backend.booking.domain.Booking;
import com.travelhub.backend.booking.dto.request.CreateBookingRequest;
import com.travelhub.backend.booking.dto.response.BookingResponse;

public interface BookingService {

    /**
     * Creates a booking for a tour, reserving slots atomically.
     *
     * @param userId id of the user creating the booking
     * @param request booking data
     * @return the created booking
     */
    BookingResponse createBooking(Long userId, CreateBookingRequest request);

    /**
     * Lists bookings owned by a given user.
     *
     * @param userId owner user id
     * @param pageable pagination and sort parameters
     * @return a page of bookings
     */
    Page<BookingResponse> listMyBookings(Long userId, Pageable pageable);

    /**
     * Fetches a booking, only visible to its owner or an admin.
     *
     * @param id booking id
     * @param currentUserId id of the user making the request
     * @param isAdmin whether the requester is an admin
     * @return the booking
     */
    BookingResponse getBooking(Long id, Long currentUserId, boolean isAdmin);

    /**
     * Cancels a booking and releases its reserved slots back to the tour.
     *
     * @param id booking id
     * @param currentUserId id of the user making the request
     * @param isAdmin whether the requester is an admin
     * @return the updated booking
     */
    BookingResponse cancelBooking(Long id, Long currentUserId, boolean isAdmin);

    /**
     * Fetches a booking entity, enforcing that only its owner or an admin may access it.
     *
     * @param id booking id
     * @param currentUserId id of the user making the request
     * @param isAdmin whether the requester is an admin
     * @return the booking entity
     */
    Booking getBookingEntityOrThrow(Long id, Long currentUserId, boolean isAdmin);

    /**
     * Transitions a pending booking to confirmed after a successful payment.
     *
     * @param id booking id
     */
    void confirmBooking(Long id);
}
