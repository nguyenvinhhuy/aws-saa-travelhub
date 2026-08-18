package com.travelhub.backend.tour.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

import com.travelhub.backend.tour.domain.Tour;
import com.travelhub.backend.tour.dto.request.TourRequest;
import com.travelhub.backend.tour.dto.response.TourResponse;

@Mapper(componentModel = "spring")
public interface TourMapper {

    /**
     * Converts a tour entity into its API response representation.
     *
     * @param tour the tour entity
     * @return the response DTO
     */
    TourResponse toResponse(Tour tour);

    /**
     * Builds a new tour entity from a create/update request.
     *
     * @param request the request DTO
     * @return a new tour entity, not yet persisted
     */
    Tour toEntity(TourRequest request);

    /**
     * Applies request fields onto an existing tour entity in place.
     *
     * @param request the request DTO
     * @param tour the entity to update
     */
    void applyRequest(TourRequest request, @MappingTarget Tour tour);
}
