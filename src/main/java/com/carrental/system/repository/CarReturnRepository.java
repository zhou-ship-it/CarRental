package com.carrental.system.repository;

import com.carrental.system.entity.Booking;
import com.carrental.system.entity.CarReturn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface CarReturnRepository extends JpaRepository<CarReturn, Long> {
    Optional<CarReturn> findByBooking(Booking booking);
}