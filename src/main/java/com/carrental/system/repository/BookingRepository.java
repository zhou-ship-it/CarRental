package com.carrental.system.repository;

import com.carrental.system.entity.Booking;
import com.carrental.system.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByCustomer(User customer);
    List<Booking> findByStatus(Booking.BookingStatus status);
    List<Booking> findByCustomerId(Long customerId);
    @Query("SELECT b FROM Booking b WHERE b.car.variant.id = :variantId " +
    	       "AND b.status IN ('APPROVED', 'COMPLETED') " +
    	       "AND b.startDate <= :endDate AND b.endDate >= :startDate")
    	List<Booking> findConflictingBookings(@Param("variantId") Long variantId,
    	                                       @Param("startDate") LocalDate startDate,
    	                                       @Param("endDate") LocalDate endDate);

    	@Query("SELECT b FROM Booking b WHERE b.car.variant.id = :variantId " +
    	       "AND b.status IN ('APPROVED', 'COMPLETED')")
    	List<Booking> findByCarVariantId(@Param("variantId") Long variantId);
    	@Query("SELECT COUNT(b) FROM Booking b WHERE b.car.variant.id = :variantId " +
    		       "AND b.status IN ('APPROVED', 'COMPLETED') " +
    		       "AND b.startDate <= :endDate AND b.endDate >= :startDate")
    		long countConflictingBookings(@Param("variantId") Long variantId,
    		                              @Param("startDate") LocalDate startDate,
    		                              @Param("endDate") LocalDate endDate);
    	List<Booking> findByCarIdAndStatus(Long carId, Booking.BookingStatus status);
    	List<Booking> findByCarIdAndStatusIn(Long carId, List<Booking.BookingStatus> statuses);
    	List<Booking> findByCarId(Long carId);
    	List<Booking> findTop10ByOrderByIdDesc();
}