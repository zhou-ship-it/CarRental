package com.carrental.system.service;

import com.carrental.system.entity.Booking;
import com.carrental.system.entity.Car;
import com.carrental.system.entity.CarVariant;
import com.carrental.system.entity.User;
import com.carrental.system.repository.BookingRepository;
import com.carrental.system.repository.CarRepository;
import com.carrental.system.repository.CarVariantRepository;
import com.carrental.system.repository.UserRepository;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final CarRepository carRepository;
    private final UserRepository userRepository;
    private final CarVariantRepository variantRepository; 

    public BookingService(BookingRepository bookingRepository, 
            CarRepository carRepository, 
            UserRepository userRepository,
            CarVariantRepository variantRepository) {  // Add this parameter
this.bookingRepository = bookingRepository;
this.carRepository = carRepository;
this.userRepository = userRepository;
this.variantRepository = variantRepository;  // Add this
}

    // Customer: Request Booking
    @Transactional
    public Booking createBooking(Long customerId, Long carId, LocalDate startDate, LocalDate endDate) {
        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer not found"));
        
        Car car = carRepository.findById(carId)
                .orElseThrow(() -> new RuntimeException("Car not found"));
        
        // Check if this specific car is currently rented
        Booking activeBooking = findActiveBookingByCarId(carId);
        if (activeBooking != null) {
            // Check if dates overlap with existing rental
            if (!(endDate.isBefore(activeBooking.getStartDate()) || startDate.isAfter(activeBooking.getEndDate()))) {
                throw new RuntimeException("This car is already rented from " + activeBooking.getStartDate() + " to " + activeBooking.getEndDate());
            }
        }
        
        // Check if car status is available
        if (car.getStatus() != Car.CarStatus.AVAILABLE) {
            throw new RuntimeException("This car is not available for booking");
        }
        
        // Check if dates are valid
        if (startDate.isBefore(LocalDate.now())) {
            throw new RuntimeException("Start date cannot be in the past");
        }
        if (endDate.isBefore(startDate) || endDate.isEqual(startDate)) {
            throw new RuntimeException("End date must be after start date");
        }
        
        // Check for existing pending booking
        boolean alreadyRequested = bookingRepository.findAll().stream()
            .anyMatch(b -> b.getCustomer().getId().equals(customerId) 
                        && b.getCar().getId().equals(carId) 
                        && b.getStatus() == Booking.BookingStatus.PENDING);
        if (alreadyRequested) {
            throw new RuntimeException("You already have a pending request for this car");
        }

        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setCar(car);
        booking.setStartDate(startDate);
        booking.setEndDate(endDate);
        booking.setStatus(Booking.BookingStatus.PENDING);
        
        return bookingRepository.save(booking);
    }
    // Admin: Approve Booking
    @Transactional
    public Booking approveBooking(Long bookingId) {
        Optional<Booking> bookingOpt = bookingRepository.findById(bookingId);
        if (bookingOpt.isEmpty()) {
            throw new RuntimeException("Booking not found");
        }

        Booking booking = bookingOpt.get();
        if (booking.getStatus() != Booking.BookingStatus.PENDING) {
            throw new RuntimeException("Booking is already processed");
        }

        // Calculate estimated price
        long days = ChronoUnit.DAYS.between(booking.getStartDate(), booking.getEndDate());
        if (days <= 0) days = 1;
        
        BigDecimal pricePerDay = booking.getCar().getVariant().getPricePerDay();
        booking.setTotalPrice(pricePerDay.multiply(BigDecimal.valueOf(days)));
        booking.setStatus(Booking.BookingStatus.APPROVED);

        return bookingRepository.save(booking);
    }

    // Admin: Reject Booking
    @Transactional
    public void rejectBooking(Long bookingId) {
        Optional<Booking> bookingOpt = bookingRepository.findById(bookingId);
        if (bookingOpt.isPresent()) {
            Booking booking = bookingOpt.get();
            if (booking.getStatus() == Booking.BookingStatus.PENDING) {
                booking.setStatus(Booking.BookingStatus.REJECTED);
                bookingRepository.save(booking);
            }
        }
    }
    
    @Transactional
    public int getAvailableCarCount(Long variantId, LocalDate startDate, LocalDate endDate) {
        // Use pessimistic lock to prevent concurrent bookings
        List<Car> carsOfVariant = carRepository.findByVariantIdAndDeletedFalseWithLock(variantId);
        int totalCars = carsOfVariant.size();
        
        if (totalCars == 0) return 0;
        
        // Count confirmed bookings (APPROVED or COMPLETED) that overlap with requested dates
        long bookedCount = bookingRepository.countConflictingBookings(variantId, startDate, endDate);
        
        int available = totalCars - (int) bookedCount;
        return Math.max(available, 0); // Never return negative
    }

    public LocalDate getNextAvailableDate(Long variantId) {
        // Get all approved/completed bookings for this variant
        List<Booking> bookings = bookingRepository.findByCarVariantId(variantId);
        
        LocalDate nextDate = LocalDate.now();
        // Simple logic: find the earliest date after all current bookings end
        for (Booking b : bookings) {
            if (b.getStatus() == Booking.BookingStatus.APPROVED 
                    || b.getStatus() == Booking.BookingStatus.COMPLETED) {
                if (b.getEndDate().isAfter(nextDate)) {
                    nextDate = b.getEndDate().plusDays(1);
                }
            }
        }
        return nextDate;
    }
    
    public Booking findActiveBookingByCarId(Long carId) {
        List<Booking> bookings = bookingRepository.findByCarId(carId);
        
        LocalDate today = LocalDate.now();
        
        for (Booking booking : bookings) {
            // Check if booking is active (APPROVED or COMPLETED) and not ended
            if ((booking.getStatus() == Booking.BookingStatus.APPROVED || 
                 booking.getStatus() == Booking.BookingStatus.COMPLETED) &&
                !booking.getEndDate().isBefore(today)) {
                return booking;
            }
        }
        return null;
    }

    public List<Booking> getAllPendingBookings() {
        return bookingRepository.findByStatus(Booking.BookingStatus.PENDING);
    }

    public List<Booking> getBookingsByCustomer(Long customerId) {
        return bookingRepository.findByCustomerId(customerId);
    }
}