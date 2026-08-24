package com.travelhub.backend.booking.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.travelhub.backend.booking.domain.Booking;
import com.travelhub.backend.booking.domain.BookingStatus;
import com.travelhub.backend.booking.dto.response.BookingResponse;
import com.travelhub.backend.tour.domain.Tour;
import com.travelhub.backend.user.domain.User;

class BookingMapperTest {

    private final BookingMapper mapper = new BookingMapperImpl();

    @Test
    void toResponse_flattensUserIdAndTourFields() {
        User user = new User();
        user.setId(1L);

        Tour tour = new Tour();
        tour.setId(10L);
        tour.setName("Da Lat Tour");

        Booking booking = new Booking();
        booking.setId(100L);
        booking.setUser(user);
        booking.setTour(tour);
        booking.setNumberOfGuests(2);
        booking.setTotalPrice(BigDecimal.valueOf(200));
        booking.setStatus(BookingStatus.PENDING);

        BookingResponse response = mapper.toResponse(booking);

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.userId()).isEqualTo(1L);
        assertThat(response.tourId()).isEqualTo(10L);
        assertThat(response.tourName()).isEqualTo("Da Lat Tour");
        assertThat(response.numberOfGuests()).isEqualTo(2);
        assertThat(response.totalPrice()).isEqualByComparingTo(BigDecimal.valueOf(200));
        assertThat(response.status()).isEqualTo(BookingStatus.PENDING);
    }
}
