package com.travelhub.backend.tour.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.travelhub.backend.tour.domain.Tour;
import com.travelhub.backend.tour.dto.request.TourRequest;
import com.travelhub.backend.tour.dto.response.TourResponse;

class TourMapperTest {

    private final TourMapper mapper = new TourMapperImpl();

    @Test
    void toResponse_mapsAllFields() {
        Tour tour = new Tour();
        tour.setId(1L);
        tour.setName("Da Lat Tour");
        tour.setDescription("Nice weather");
        tour.setDestination("Da Lat");
        tour.setPrice(BigDecimal.valueOf(100));
        tour.setDurationDays(3);
        tour.setAvailableSlots(10);
        tour.setStartDate(LocalDate.of(2026, 1, 1));

        TourResponse response = mapper.toResponse(tour);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Da Lat Tour");
        assertThat(response.description()).isEqualTo("Nice weather");
        assertThat(response.destination()).isEqualTo("Da Lat");
        assertThat(response.price()).isEqualByComparingTo(BigDecimal.valueOf(100));
        assertThat(response.durationDays()).isEqualTo(3);
        assertThat(response.availableSlots()).isEqualTo(10);
        assertThat(response.startDate()).isEqualTo(LocalDate.of(2026, 1, 1));
    }

    @Test
    void toEntity_ignoresIdAndTimestamps() {
        TourRequest request = new TourRequest("Da Lat Tour", "Nice weather", "Da Lat", BigDecimal.valueOf(100), 3, 10,
                LocalDate.of(2026, 1, 1));

        Tour entity = mapper.toEntity(request);

        assertThat(entity.getId()).isNull();
        assertThat(entity.getCreatedAt()).isNull();
        assertThat(entity.getUpdatedAt()).isNull();
        assertThat(entity.getName()).isEqualTo("Da Lat Tour");
        assertThat(entity.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(100));
        assertThat(entity.getAvailableSlots()).isEqualTo(10);
    }

    @Test
    void applyRequest_updatesFieldsInPlace_keepsIdAndTimestamps() {
        Tour existing = new Tour();
        existing.setId(1L);
        existing.setName("Old name");
        existing.setDestination("Old dest");
        existing.setPrice(BigDecimal.valueOf(50));
        existing.setDurationDays(2);
        existing.setAvailableSlots(5);
        existing.setStartDate(LocalDate.of(2025, 1, 1));

        TourRequest request = new TourRequest("New name", "New desc", "New dest", BigDecimal.valueOf(200), 4, 8,
                LocalDate.of(2026, 6, 1));

        mapper.applyRequest(request, existing);

        assertThat(existing.getId()).isEqualTo(1L);
        assertThat(existing.getName()).isEqualTo("New name");
        assertThat(existing.getDestination()).isEqualTo("New dest");
        assertThat(existing.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(200));
        assertThat(existing.getDurationDays()).isEqualTo(4);
        assertThat(existing.getAvailableSlots()).isEqualTo(8);
        assertThat(existing.getStartDate()).isEqualTo(LocalDate.of(2026, 6, 1));
    }
}
