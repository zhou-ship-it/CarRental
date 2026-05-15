package com.carrental.system.repository;

import com.carrental.system.entity.CarVariant;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CarVariantRepository extends JpaRepository<CarVariant, Long> {
    
    // Get all non-deleted variants
    List<CarVariant> findByDeletedFalse();
    
    // Get variant by ID only if not deleted
    Optional<CarVariant> findByIdAndDeletedFalse(Long id);
    
    // Count available cars for a variant (not deleted)
    @Query("SELECT COUNT(c) FROM Car c WHERE c.variant.id = :variantId AND c.deleted = false")
    long countAvailableCarsByVariantId(@Param("variantId") Long variantId);
    
    // Get all non-deleted variants ordered by brand or name
    List<CarVariant> findByDeletedFalseOrderByBrandAscModelNameAsc();
    
    // Check if variant exists and is not deleted
    boolean existsByIdAndDeletedFalse(Long id);
}