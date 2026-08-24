package com.travelhub.backend.booking.service.impl;

import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.travelhub.backend.booking.domain.Booking;
import com.travelhub.backend.booking.domain.BookingStatus;
import com.travelhub.backend.booking.dto.request.CreateBookingRequest;
import com.travelhub.backend.booking.dto.response.BookingResponse;
import com.travelhub.backend.booking.mapper.BookingMapper;
import com.travelhub.backend.booking.repository.BookingRepository;
import com.travelhub.backend.booking.service.BookingService;
import com.travelhub.backend.common.exception.BadRequestException;
import com.travelhub.backend.common.exception.ForbiddenException;
import com.travelhub.backend.common.exception.ResourceNotFoundException;
import com.travelhub.backend.tour.domain.Tour;
import com.travelhub.backend.tour.service.TourService;
import com.travelhub.backend.user.domain.User;
import com.travelhub.backend.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final BookingMapper bookingMapper;
    private final TourService tourService;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public BookingResponse createBooking(Long userId, CreateBookingRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found, id=" + userId));
        Tour tour = tourService.getTourEntityOrThrow(request.tourId());

        // Reserve slots first: if this throws, no booking row is created at all.
        tourService.decrementSlots(tour.getId(), request.numberOfGuests());

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setTour(tour);
        booking.setNumberOfGuests(request.numberOfGuests());
        booking.setTotalPrice(tour.getPrice().multiply(BigDecimal.valueOf(request.numberOfGuests())));
        booking.setStatus(BookingStatus.PENDING);

        return bookingMapper.toResponse(bookingRepository.save(booking));
    }

    @Override
    public Page<BookingResponse> listMyBookings(Long userId, Pageable pageable) {
        return bookingRepository.findByUserId(userId, pageable).map(bookingMapper::toResponse);
    }

    @Override
    public BookingResponse getBooking(Long id, Long currentUserId, boolean isAdmin) {
        return bookingMapper.toResponse(getBookingEntityOrThrow(id, currentUserId, isAdmin));
    }

    @Override
    @Transactional
    public BookingResponse cancelBooking(Long id, Long currentUserId, boolean isAdmin) {
        Booking booking = getBookingEntityOrThrow(id, currentUserId, isAdmin);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("Booking already cancelled, id=" + id);
        }

        booking.setStatus(BookingStatus.CANCELLED);
        tourService.restoreSlots(booking.getTour().getId(), booking.getNumberOfGuests());

        return bookingMapper.toResponse(bookingRepository.save(booking));
    }

    @Override
    public Booking getBookingEntityOrThrow(Long id, Long currentUserId, boolean isAdmin) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found, id=" + id));
        if (!isAdmin && !booking.getUser().getId().equals(currentUserId)) {
            throw new ForbiddenException("Not allowed to access booking id=" + id);
        }
        return booking;
    }

    @Override
    @Transactional
    public void confirmBooking(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found, id=" + id));
        booking.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);
    }
}
