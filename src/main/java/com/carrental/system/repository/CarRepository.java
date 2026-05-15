package com.carrental.system.repository;

import com.carrental.system.entity.Car;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface CarRepository extends JpaRepository<Car, Long> {
    Optional<Car> findByRegistrationNumber(String registrationNumber);
    List<Car> findByStatus(Car.CarStatus status);
    List<Car> findByVariantId(Long variantId);
 // Replace or add alongside findAll()
    List<Car> findByDeletedFalse();

    // Add this to check dependency before deleting a variant
    long countByVariantIdAndDeletedFalse(Long variantId);
    List<Car> findByVariantIdAndDeletedFalse(Long variantId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Car c WHERE c.variant.id = :variantId AND c.deleted = false")
    List<Car> findByVariantIdAndDeletedFalseWithLock(@Param("variantId") Long variantId);
    long countByVariantId(Long variantId);
    long countByStatus(Car.CarStatus status);
}