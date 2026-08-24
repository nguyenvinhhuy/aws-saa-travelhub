package com.travelhub.backend.payment.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "idempotency_keys", uniqueConstraints = @UniqueConstraint(columnNames = { "user_id", "idempotency_key" }))
@Getter
@NoArgsConstructor
public class IdempotencyKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "idempotency_key", nullable = false)
    private String idempotencyKey;

    @Column(name = "payment_id", nullable = false)
    private Long paymentId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Records that a client's idempotency key resolved to a given payment.
     *
     * @param userId id of the user who made the request
     * @param idempotencyKey the client-supplied idempotency key
     * @param paymentId id of the payment this key resolved to
     */
    public IdempotencyKey(Long userId, String idempotencyKey, Long paymentId) {
        this.userId = userId;
        this.idempotencyKey = idempotencyKey;
        this.paymentId = paymentId;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
