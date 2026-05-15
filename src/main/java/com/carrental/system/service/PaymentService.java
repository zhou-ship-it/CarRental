package com.carrental.system.service;

import com.carrental.system.entity.Booking;
import com.carrental.system.entity.Car;
import com.carrental.system.entity.Payment;
import com.carrental.system.repository.BookingRepository;
import com.carrental.system.repository.CarRepository;
import com.carrental.system.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final CarRepository carRepository;

    public PaymentService(PaymentRepository paymentRepository, BookingRepository bookingRepository, CarRepository carRepository) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.carRepository = carRepository;
    }

    @Transactional
    public Payment processPayment(Long bookingId, String transactionId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (booking.getStatus() != Booking.BookingStatus.APPROVED) {
            throw new RuntimeException("Can only pay for APPROVED bookings.");
        }

        // Create Payment Record
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setTransactionId(transactionId); // Simulated Stripe ID
        payment.setAmount(booking.getTotalPrice());
        payment.setPaymentStatus("SUCCESS");
        payment.setPaymentDate(LocalDateTime.now());

        // Update Car Status to RENTED
        Car car = booking.getCar();
        car.setStatus(Car.CarStatus.RENTED);
        carRepository.save(car);

        // Update Booking Status
        booking.setStatus(Booking.BookingStatus.COMPLETED);
        bookingRepository.save(booking);

        return paymentRepository.save(payment);
    }
}