package com.carrental.system.service;

import com.carrental.system.entity.Booking;
import com.carrental.system.entity.Car;
import com.carrental.system.entity.CarReturn;
import com.carrental.system.repository.BookingRepository;
import com.carrental.system.repository.CarRepository;
import com.carrental.system.repository.CarReturnRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Service
public class CarReturnService {

    private final CarReturnRepository carReturnRepository;
    private final BookingRepository bookingRepository;
    private final CarRepository carRepository;

    public CarReturnService(CarReturnRepository carReturnRepository, BookingRepository bookingRepository, CarRepository carRepository) {
        this.carReturnRepository = carReturnRepository;
        this.bookingRepository = bookingRepository;
        this.carRepository = carRepository;
    }

    @Transactional
    public CarReturn processReturn(Long bookingId, LocalDateTime actualReturnDate, String remarks) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (booking.getStatus() != Booking.BookingStatus.COMPLETED) {
            throw new RuntimeException("Cannot return a car for a booking that is not paid/completed. Current status: " + booking.getStatus());
        }

        // Check if already returned
        if (carReturnRepository.findByBooking(booking).isPresent()) {
            throw new RuntimeException("Car has already been returned.");
        }

        // Calculate Late Fee per 10 minutes
        long minutesLate = 0;
        if (actualReturnDate.isAfter(booking.getEndDate().atTime(23, 59, 59))) {
            LocalDateTime expectedEndDateTime = booking.getEndDate().atTime(23, 59, 59);
            minutesLate = java.time.Duration.between(expectedEndDateTime, actualReturnDate).toMinutes();
        }
        
        java.math.BigDecimal additionalCharges = java.math.BigDecimal.ZERO;
        if (minutesLate > 0) {
            // Calculate how many 10-minute blocks (round up)
            long tenMinuteBlocks = (long) Math.ceil(minutesLate / 10.0);
            java.math.BigDecimal feePerBlock = booking.getCar().getVariant().getLateFeePer10Minutes();
            additionalCharges = feePerBlock.multiply(java.math.BigDecimal.valueOf(tenMinuteBlocks));
        }

        CarReturn carReturn = new CarReturn();
        carReturn.setBooking(booking);
        carReturn.setActualReturnDate(actualReturnDate);
        carReturn.setAdditionalCharges(additionalCharges);
        carReturn.setRemarks(remarks);

        // Mark Car as AVAILABLE
        Car car = booking.getCar();
        car.setStatus(Car.CarStatus.AVAILABLE);
        carRepository.save(car);

        return carReturnRepository.save(carReturn);
    }
}