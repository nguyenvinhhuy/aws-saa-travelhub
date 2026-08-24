package com.travelhub.backend.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelhub.backend.payment.domain.IdempotencyKey;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, Long> {

    /**
     * Finds a previously recorded idempotency key for a user.
     *
     * @param userId id of the user who made the request
     * @param idempotencyKey the client-supplied idempotency key
     * @return the matching record, if any
     */
    Optional<IdempotencyKey> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);
}
