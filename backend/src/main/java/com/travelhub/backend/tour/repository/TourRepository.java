package com.travelhub.backend.tour.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.travelhub.backend.tour.domain.Tour;

public interface TourRepository extends JpaRepository<Tour, Long> {

    /**
     * Atomically decrements a tour's available slots if enough slots remain.
     *
     * @param id tour id
     * @param guests number of slots to reserve
     * @return number of rows updated (0 means not enough slots or tour not found)
     */
    @Modifying
    @Query("UPDATE Tour t SET t.availableSlots = t.availableSlots - :guests "
            + "WHERE t.id = :id AND t.availableSlots >= :guests")
    int decrementAvailableSlots(@Param("id") Long id, @Param("guests") int guests);

    /**
     * Atomically restores a tour's available slots, e.g. after a booking cancellation.
     *
     * @param id tour id
     * @param guests number of slots to release
     * @return number of rows updated (0 means tour not found)
     */
    @Modifying
    @Query("UPDATE Tour t SET t.availableSlots = t.availableSlots + :guests WHERE t.id = :id")
    int restoreAvailableSlots(@Param("id") Long id, @Param("guests") int guests);
}
