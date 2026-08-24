package com.travelhub.backend.tour.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.travelhub.backend.common.exception.BadRequestException;
import com.travelhub.backend.common.exception.ResourceNotFoundException;
import com.travelhub.backend.tour.domain.Tour;
import com.travelhub.backend.tour.dto.request.TourRequest;
import com.travelhub.backend.tour.dto.response.TourResponse;
import com.travelhub.backend.tour.mapper.TourMapper;
import com.travelhub.backend.tour.repository.TourRepository;

@ExtendWith(MockitoExtension.class)
class TourServiceImplTest {

    @Mock
    private TourRepository tourRepository;
    @Mock
    private TourMapper tourMapper;

    private TourServiceImpl tourService;

    @BeforeEach
    void setUp() {
        tourService = new TourServiceImpl(tourRepository, tourMapper);
    }

    private Tour buildTour(Long id) {
        Tour tour = new Tour();
        tour.setId(id);
        tour.setName("Da Lat Tour");
        tour.setDestination("Da Lat");
        tour.setPrice(BigDecimal.valueOf(100));
        tour.setDurationDays(3);
        tour.setAvailableSlots(10);
        tour.setStartDate(LocalDate.now().plusDays(10));
        return tour;
    }

    @Test
    void listTours_mapsPageOfEntitiesToResponses() {
        Tour tour = buildTour(1L);
        TourResponse response = new TourResponse(1L, "Da Lat Tour", null, "Da Lat", BigDecimal.valueOf(100), 3, 10,
                tour.getStartDate());
        Pageable pageable = Pageable.unpaged();
        when(tourRepository.findAll(pageable)).thenReturn(new PageImpl<>(java.util.List.of(tour)));
        when(tourMapper.toResponse(tour)).thenReturn(response);

        Page<TourResponse> result = tourService.listTours(pageable);

        assertThat(result.getContent()).containsExactly(response);
    }

    @Test
    void getTour_found_returnsMappedResponse() {
        Tour tour = buildTour(1L);
        TourResponse response = new TourResponse(1L, "Da Lat Tour", null, "Da Lat", BigDecimal.valueOf(100), 3, 10,
                tour.getStartDate());
        when(tourRepository.findById(1L)).thenReturn(Optional.of(tour));
        when(tourMapper.toResponse(tour)).thenReturn(response);

        assertThat(tourService.getTour(1L)).isEqualTo(response);
    }

    @Test
    void getTourEntityOrThrow_notFound_throwsResourceNotFound() {
        when(tourRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tourService.getTourEntityOrThrow(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createTour_savesMappedEntity() {
        TourRequest request = new TourRequest("Da Lat Tour", null, "Da Lat", BigDecimal.valueOf(100), 3, 10,
                LocalDate.now().plusDays(10));
        Tour entity = buildTour(null);
        Tour saved = buildTour(1L);
        TourResponse response = new TourResponse(1L, "Da Lat Tour", null, "Da Lat", BigDecimal.valueOf(100), 3, 10,
                entity.getStartDate());
        when(tourMapper.toEntity(request)).thenReturn(entity);
        when(tourRepository.save(entity)).thenReturn(saved);
        when(tourMapper.toResponse(saved)).thenReturn(response);

        assertThat(tourService.createTour(request)).isEqualTo(response);
    }

    @Test
    void updateTour_appliesRequestOntoExistingEntity() {
        Tour existing = buildTour(1L);
        TourRequest request = new TourRequest("New name", null, "Da Lat", BigDecimal.valueOf(150), 3, 5,
                existing.getStartDate());
        TourResponse response = new TourResponse(1L, "New name", null, "Da Lat", BigDecimal.valueOf(150), 3, 5,
                existing.getStartDate());
        when(tourRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(tourRepository.save(existing)).thenReturn(existing);
        when(tourMapper.toResponse(existing)).thenReturn(response);

        assertThat(tourService.updateTour(1L, request)).isEqualTo(response);
        verify(tourMapper).applyRequest(request, existing);
    }

    @Test
    void deleteTour_found_deletesEntity() {
        Tour existing = buildTour(1L);
        when(tourRepository.findById(1L)).thenReturn(Optional.of(existing));

        tourService.deleteTour(1L);

        verify(tourRepository).delete(existing);
    }

    @Test
    void decrementSlots_enoughSlots_succeeds() {
        when(tourRepository.decrementAvailableSlots(1L, 2)).thenReturn(1);

        tourService.decrementSlots(1L, 2);

        verify(tourRepository, times(1)).decrementAvailableSlots(eq(1L), eq(2));
    }

    @Test
    void decrementSlots_notEnoughSlots_throwsBadRequest() {
        when(tourRepository.decrementAvailableSlots(1L, 999)).thenReturn(0);

        assertThatThrownBy(() -> tourService.decrementSlots(1L, 999)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void restoreSlots_tourExists_succeeds() {
        when(tourRepository.restoreAvailableSlots(1L, 2)).thenReturn(1);

        tourService.restoreSlots(1L, 2);

        verify(tourRepository).restoreAvailableSlots(1L, 2);
    }

    @Test
    void restoreSlots_tourNotFound_throwsResourceNotFound() {
        when(tourRepository.restoreAvailableSlots(99L, 2)).thenReturn(0);

        assertThatThrownBy(() -> tourService.restoreSlots(99L, 2)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void decrementSlots_neverUsesReadThenSave() {
        // Contract check: TourServiceImpl must not fetch-then-save for a contended counter (CLAUDE.md rule).
        when(tourRepository.decrementAvailableSlots(1L, 1)).thenReturn(1);

        tourService.decrementSlots(1L, 1);

        verify(tourRepository, never()).findById(any());
        verify(tourRepository, never()).save(any());
    }
}
