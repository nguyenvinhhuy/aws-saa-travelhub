package com.travelhub.backend.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelhub.backend.payment.domain.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
}
