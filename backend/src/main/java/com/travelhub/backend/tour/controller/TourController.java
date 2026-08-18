package com.travelhub.backend.tour.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travelhub.backend.tour.dto.request.TourRequest;
import com.travelhub.backend.tour.dto.response.TourResponse;
import com.travelhub.backend.tour.service.TourService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/tours")
@RequiredArgsConstructor
public class TourController {

    private final TourService tourService;

    // Authorization for these 5 endpoints is declared in SecurityConfig, not repeated here.

    /**
     * Lists tours in a paginated form.
     *
     * @param pageable pagination and sort parameters
     * @return a page of tours
     */
    @GetMapping
    public Page<TourResponse> listTours(Pageable pageable) {
        return tourService.listTours(pageable);
    }

    /**
     * Fetches a single tour by id.
     *
     * @param id tour id
     * @return the tour
     */
    @GetMapping("/{id}")
    public TourResponse getTour(@PathVariable Long id) {
        return tourService.getTour(id);
    }

    /**
     * Creates a new tour.
     *
     * @param request tour data
     * @return the created tour
     */
    @PostMapping
    public ResponseEntity<TourResponse> createTour(@Valid @RequestBody TourRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tourService.createTour(request));
    }

    /**
     * Updates an existing tour.
     *
     * @param id tour id
     * @param request new tour data
     * @return the updated tour
     */
    @PutMapping("/{id}")
    public TourResponse updateTour(@PathVariable Long id, @Valid @RequestBody TourRequest request) {
        return tourService.updateTour(id, request);
    }

    /**
     * Deletes a tour.
     *
     * @param id tour id
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTour(@PathVariable Long id) {
        tourService.deleteTour(id);
        return ResponseEntity.noContent().build();
    }
}
