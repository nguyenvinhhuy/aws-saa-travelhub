package com.travelhub.backend.booking.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.travelhub.backend.booking.domain.Booking;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * Lists bookings owned by a given user.
     *
     * @param userId owner user id
     * @param pageable pagination and sort parameters
     * @return a page of bookings
     */
    Page<Booking> findByUserId(Long userId, Pageable pageable);
}
