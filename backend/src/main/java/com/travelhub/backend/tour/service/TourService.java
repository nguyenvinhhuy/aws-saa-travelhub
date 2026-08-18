package com.travelhub.backend.tour.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.travelhub.backend.tour.domain.Tour;
import com.travelhub.backend.tour.dto.request.TourRequest;
import com.travelhub.backend.tour.dto.response.TourResponse;

public interface TourService {

    /**
     * Lists tours in a paginated form.
     *
     * @param pageable pagination and sort parameters
     * @return a page of tours
     */
    Page<TourResponse> listTours(Pageable pageable);

    /**
     * Fetches a single tour for API consumers.
     *
     * @param id tour id
     * @return the tour
     */
    TourResponse getTour(Long id);

    /**
     * Fetches the tour entity for internal use by other services (e.g. booking).
     *
     * @param id tour id
     * @return the tour entity
     */
    Tour getTourEntityOrThrow(Long id);

    /**
     * Creates a new tour.
     *
     * @param request tour data
     * @return the created tour
     */
    TourResponse createTour(TourRequest request);

    /**
     * Updates an existing tour.
     *
     * @param id tour id
     * @param request new tour data
     * @return the updated tour
     */
    TourResponse updateTour(Long id, TourRequest request);

    /**
     * Deletes a tour.
     *
     * @param id tour id
     */
    void deleteTour(Long id);

    /**
     * Reserves slots on a tour, failing if not enough slots remain.
     *
     * @param tourId tour id
     * @param guests number of slots to reserve
     */
    void decrementSlots(Long tourId, int guests);

    /**
     * Releases previously reserved slots back to a tour.
     *
     * @param tourId tour id
     * @param guests number of slots to release
     */
    void restoreSlots(Long tourId, int guests);
}
