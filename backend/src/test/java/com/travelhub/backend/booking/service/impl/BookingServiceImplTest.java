package com.travelhub.backend.booking.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.travelhub.backend.booking.domain.Booking;
import com.travelhub.backend.booking.domain.BookingStatus;
import com.travelhub.backend.booking.dto.request.CreateBookingRequest;
import com.travelhub.backend.booking.dto.response.BookingResponse;
import com.travelhub.backend.booking.mapper.BookingMapper;
import com.travelhub.backend.booking.repository.BookingRepository;
import com.travelhub.backend.common.exception.BadRequestException;
import com.travelhub.backend.common.exception.ForbiddenException;
import com.travelhub.backend.common.exception.ResourceNotFoundException;
import com.travelhub.backend.tour.domain.Tour;
import com.travelhub.backend.tour.service.TourService;
import com.travelhub.backend.user.domain.User;
import com.travelhub.backend.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private BookingMapper bookingMapper;
    @Mock
    private TourService tourService;
    @Mock
    private UserRepository userRepository;

    private BookingServiceImpl bookingService;

    @BeforeEach
    void setUp() {
        bookingService = new BookingServiceImpl(bookingRepository, bookingMapper, tourService, userRepository);
    }

    private User buildUser(Long id) {
        User user = new User();
        user.setId(id);
        return user;
    }

    private Tour buildTour(Long id) {
        Tour tour = new Tour();
        tour.setId(id);
        tour.setPrice(BigDecimal.valueOf(100));
        tour.setStartDate(LocalDate.now().plusDays(5));
        return tour;
    }

    private Booking buildBooking(Long id, User owner, Tour tour, BookingStatus status) {
        Booking booking = new Booking();
        booking.setId(id);
        booking.setUser(owner);
        booking.setTour(tour);
        booking.setNumberOfGuests(2);
        booking.setTotalPrice(BigDecimal.valueOf(200));
        booking.setStatus(status);
        return booking;
    }

    @Test
    void createBooking_reservesSlotsBeforeSavingBooking() {
        User user = buildUser(1L);
        Tour tour = buildTour(10L);
        CreateBookingRequest request = new CreateBookingRequest(10L, 2);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(tourService.getTourEntityOrThrow(10L)).thenReturn(tour);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
        BookingResponse response = new BookingResponse(1L, 1L, 10L, "Tour", 2, BigDecimal.valueOf(200),
                BookingStatus.PENDING, null);
        when(bookingMapper.toResponse(any(Booking.class))).thenReturn(response);

        BookingResponse result = bookingService.createBooking(1L, request);

        assertThat(result).isEqualTo(response);
        verify(tourService).decrementSlots(10L, 2);

        var inOrder = org.mockito.Mockito.inOrder(tourService, bookingRepository);
        inOrder.verify(tourService).decrementSlots(10L, 2);
        inOrder.verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void createBooking_userNotFound_throwsResourceNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.createBooking(1L, new CreateBookingRequest(10L, 2)))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(tourService, never()).decrementSlots(any(), anyInt());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createBooking_notEnoughSlots_bubblesUpWithoutSavingBooking() {
        User user = buildUser(1L);
        Tour tour = buildTour(10L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(tourService.getTourEntityOrThrow(10L)).thenReturn(tour);
        org.mockito.Mockito.doThrow(new BadRequestException("Not enough available slots for tour id=10"))
                .when(tourService).decrementSlots(10L, 999);

        assertThatThrownBy(() -> bookingService.createBooking(1L, new CreateBookingRequest(10L, 999)))
                .isInstanceOf(BadRequestException.class);

        verify(bookingRepository, never()).save(any());
    }

    @Test
    void getBookingEntityOrThrow_owner_returnsBooking() {
        User owner = buildUser(1L);
        Booking booking = buildBooking(1L, owner, buildTour(10L), BookingStatus.PENDING);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        assertThat(bookingService.getBookingEntityOrThrow(1L, 1L, false)).isEqualTo(booking);
    }

    @Test
    void getBookingEntityOrThrow_admin_returnsBookingEvenIfNotOwner() {
        User owner = buildUser(1L);
        Booking booking = buildBooking(1L, owner, buildTour(10L), BookingStatus.PENDING);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        assertThat(bookingService.getBookingEntityOrThrow(1L, 999L, true)).isEqualTo(booking);
    }

    @Test
    void getBookingEntityOrThrow_notOwnerNotAdmin_throwsForbidden() {
        User owner = buildUser(1L);
        Booking booking = buildBooking(1L, owner, buildTour(10L), BookingStatus.PENDING);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.getBookingEntityOrThrow(1L, 999L, false))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void getBookingEntityOrThrow_notFound_throwsResourceNotFound() {
        when(bookingRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.getBookingEntityOrThrow(99L, 1L, false))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void cancelBooking_pending_cancelsAndRestoresSlots() {
        User owner = buildUser(1L);
        Tour tour = buildTour(10L);
        Booking booking = buildBooking(1L, owner, tour, BookingStatus.PENDING);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);
        BookingResponse response = new BookingResponse(1L, 1L, 10L, "Tour", 2, BigDecimal.valueOf(200),
                BookingStatus.CANCELLED, null);
        when(bookingMapper.toResponse(booking)).thenReturn(response);

        BookingResponse result = bookingService.cancelBooking(1L, 1L, false);

        assertThat(result).isEqualTo(response);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(tourService).restoreSlots(10L, 2);
    }

    @Test
    void cancelBooking_alreadyCancelled_throwsBadRequest() {
        User owner = buildUser(1L);
        Booking booking = buildBooking(1L, owner, buildTour(10L), BookingStatus.CANCELLED);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(1L, 1L, false))
                .isInstanceOf(BadRequestException.class);

        verify(tourService, never()).restoreSlots(any(), anyInt());
    }

    @Test
    void listMyBookings_mapsPageOfEntities() {
        User owner = buildUser(1L);
        Booking booking = buildBooking(1L, owner, buildTour(10L), BookingStatus.PENDING);
        var pageable = org.springframework.data.domain.Pageable.unpaged();
        when(bookingRepository.findByUserId(1L, pageable))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(java.util.List.of(booking)));
        BookingResponse response = new BookingResponse(1L, 1L, 10L, "Tour", 2, BigDecimal.valueOf(200),
                BookingStatus.PENDING, null);
        when(bookingMapper.toResponse(booking)).thenReturn(response);

        assertThat(bookingService.listMyBookings(1L, pageable).getContent()).containsExactly(response);
    }

    @Test
    void confirmBooking_setsStatusToConfirmed() {
        Booking booking = buildBooking(1L, buildUser(1L), buildTour(10L), BookingStatus.PENDING);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        bookingService.confirmBooking(1L);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        verify(bookingRepository, times(1)).save(booking);
    }

    @Test
    void confirmBooking_notFound_throwsResourceNotFound() {
        when(bookingRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.confirmBooking(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    private static int anyInt() {
        return org.mockito.ArgumentMatchers.anyInt();
    }
}
