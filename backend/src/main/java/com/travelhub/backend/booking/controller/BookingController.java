package com.travelhub.backend.booking.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travelhub.backend.booking.dto.request.CreateBookingRequest;
import com.travelhub.backend.booking.dto.response.BookingResponse;
import com.travelhub.backend.booking.service.BookingService;
import com.travelhub.backend.common.security.JwtPrincipal;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    /**
     * Creates a booking for the current user.
     *
     * @param principal the authenticated user
     * @param request booking data
     * @return the created booking
     */
    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(
            @AuthenticationPrincipal JwtPrincipal principal, @Valid @RequestBody CreateBookingRequest request) {
        BookingResponse response = bookingService.createBooking(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Lists bookings owned by the current user.
     *
     * @param principal the authenticated user
     * @param pageable pagination and sort parameters
     * @return a page of bookings
     */
    @GetMapping
    public Page<BookingResponse> listMyBookings(@AuthenticationPrincipal JwtPrincipal principal, Pageable pageable) {
        return bookingService.listMyBookings(principal.userId(), pageable);
    }

    /**
     * Fetches a booking by id, only visible to its owner or an admin.
     *
     * @param principal the authenticated user
     * @param id booking id
     * @return the booking
     */
    @GetMapping("/{id}")
    public BookingResponse getBooking(@AuthenticationPrincipal JwtPrincipal principal, @PathVariable Long id) {
        return bookingService.getBooking(id, principal.userId(), principal.isAdmin());
    }

    /**
     * Cancels a booking, releasing its reserved slots back to the tour.
     *
     * @param principal the authenticated user
     * @param id booking id
     * @return the updated booking
     */
    @PatchMapping("/{id}/cancel")
    public BookingResponse cancelBooking(@AuthenticationPrincipal JwtPrincipal principal, @PathVariable Long id) {
        return bookingService.cancelBooking(id, principal.userId(), principal.isAdmin());
    }
}
