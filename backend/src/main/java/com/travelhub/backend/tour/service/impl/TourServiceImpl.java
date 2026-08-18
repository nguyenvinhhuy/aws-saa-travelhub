package com.travelhub.backend.tour.service.impl;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.travelhub.backend.common.exception.BadRequestException;
import com.travelhub.backend.common.exception.ResourceNotFoundException;
import com.travelhub.backend.tour.domain.Tour;
import com.travelhub.backend.tour.dto.request.TourRequest;
import com.travelhub.backend.tour.dto.response.TourResponse;
import com.travelhub.backend.tour.mapper.TourMapper;
import com.travelhub.backend.tour.repository.TourRepository;
import com.travelhub.backend.tour.service.TourService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TourServiceImpl implements TourService {

    private final TourRepository tourRepository;
    private final TourMapper tourMapper;

    @Override
    public Page<TourResponse> listTours(Pageable pageable) {
        return tourRepository.findAll(pageable).map(tourMapper::toResponse);
    }

    @Override
    public TourResponse getTour(Long id) {
        return tourMapper.toResponse(getTourEntityOrThrow(id));
    }

    @Override
    public Tour getTourEntityOrThrow(Long id) {
        return tourRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tour not found, id=" + id));
    }

    @Override
    @Transactional
    public TourResponse createTour(TourRequest request) {
        Tour tour = tourMapper.toEntity(request);
        return tourMapper.toResponse(tourRepository.save(tour));
    }

    @Override
    @Transactional
    public TourResponse updateTour(Long id, TourRequest request) {
        Tour tour = getTourEntityOrThrow(id);
        tourMapper.applyRequest(request, tour);
        return tourMapper.toResponse(tourRepository.save(tour));
    }

    @Override
    @Transactional
    public void deleteTour(Long id) {
        tourRepository.delete(getTourEntityOrThrow(id));
    }

    @Override
    @Transactional
    public void decrementSlots(Long tourId, int guests) {
        // Single atomic UPDATE with a WHERE guard, not read-then-save, so concurrent bookings can't race.
        int updated = tourRepository.decrementAvailableSlots(tourId, guests);
        if (updated == 0) {
            throw new BadRequestException("Not enough available slots for tour id=" + tourId);
        }
    }

    @Override
    @Transactional
    public void restoreSlots(Long tourId, int guests) {
        int updated = tourRepository.restoreAvailableSlots(tourId, guests);
        if (updated == 0) {
            throw new ResourceNotFoundException("Tour not found, id=" + tourId);
        }
    }
}
