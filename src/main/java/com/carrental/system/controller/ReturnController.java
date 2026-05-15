package com.carrental.system.controller;

import com.carrental.system.entity.Booking;
import com.carrental.system.entity.Car;
import com.carrental.system.entity.CarReturn;
import com.carrental.system.entity.CarVariant;
import com.carrental.system.service.BookingService;
import com.carrental.system.service.CarReturnService;
import com.carrental.system.service.CarService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/return-dashboard")
public class ReturnController {

    private final CarService carService;
    private final BookingService bookingService;
    private final CarReturnService carReturnService;

    public ReturnController(CarService carService, BookingService bookingService, CarReturnService carReturnService) {
        this.carService = carService;
        this.bookingService = bookingService;
        this.carReturnService = carReturnService;
    }

    @GetMapping
    public String showReturnDashboard(@RequestParam(value = "variantId", required = false) Long variantId, Model model) {
        List<CarVariant> variants = carService.getAllVariants();
        model.addAttribute("variants", variants);
        model.addAttribute("selectedVariantId", variantId);
        
        if (variantId != null) {
            // Get all cars for selected variant (both rented and available)
            List<Car> cars = carService.getCarsByVariantId(variantId);
            
            // For each car, find active booking (if any)
            List<CarWithBooking> carsWithBookings = cars.stream().map(car -> {
                CarWithBooking cwb = new CarWithBooking();
                cwb.setCar(car);
                Booking activeBooking = bookingService.findActiveBookingByCarId(car.getId());
                cwb.setActiveBooking(activeBooking);
                if (activeBooking != null) {
                    cwb.setRentalStatus("RENTED");
                    cwb.setCustomerName(activeBooking.getCustomer().getFullName());
                    cwb.setCustomerEmail(activeBooking.getCustomer().getEmail());
                    cwb.setRentalStartDate(activeBooking.getStartDate());
                    cwb.setRentalEndDate(activeBooking.getEndDate());
                    
                    // Calculate late fee if applicable
                    if (activeBooking.getEndDate().isBefore(LocalDate.now())) {
                        long daysLate = java.time.temporal.ChronoUnit.DAYS.between(activeBooking.getEndDate(), LocalDate.now());
                        cwb.setDaysLate((int) daysLate);
                        // For display, show estimated fee
                        java.math.BigDecimal feePerBlock = car.getVariant().getLateFeePer10Minutes();
                        // Rough estimate: assume 1 day = 144 ten-minute blocks
                        long estimatedBlocks = daysLate * 144;
                        cwb.setLateFee(feePerBlock.multiply(java.math.BigDecimal.valueOf(estimatedBlocks)));
                    }
                } else {
                    cwb.setRentalStatus("AVAILABLE");
                }
                return cwb;
            }).collect(Collectors.toList());
            
            model.addAttribute("carsWithBookings", carsWithBookings);
        }
        
        return "admin/return-dashboard";
    }
    
    @PostMapping("/return/{carId}")
    public String processReturn(@PathVariable Long carId,
                                @RequestParam("bookingId") Long bookingId,
                                @RequestParam("actualReturnDate") String actualReturnDateStr,
                                @RequestParam(value = "remarks", required = false) String remarks,
                                RedirectAttributes redirectAttributes) {
        try {
            LocalDateTime actualReturnDate = LocalDateTime.parse(actualReturnDateStr + "T00:00:00");
            
            // Process the return
            CarReturn carReturn = carReturnService.processReturn(bookingId, actualReturnDate, remarks);
            
            // Also update the car status to AVAILABLE
            Car car = carService.getCarById(carId);
            car.setStatus(Car.CarStatus.AVAILABLE);
            carService.updateCar(car);
            
            String receiptInfo = "✓ Return processed successfully!\n" +
                                "Booking #: " + bookingId + "\n" +
                                "Late fee: $" + carReturn.getAdditionalCharges();
            redirectAttributes.addFlashAttribute("success", receiptInfo);
            redirectAttributes.addFlashAttribute("showReceipt", true);
            redirectAttributes.addFlashAttribute("receiptBookingId", bookingId);
            redirectAttributes.addFlashAttribute("receiptCharges", carReturn.getAdditionalCharges());
            
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Error processing return: " + e.getMessage());
        }
        
        return "redirect:/admin/return-dashboard";
    }
    
    // Inner class for combined data
    public static class CarWithBooking {
        private Car car;
        private Booking activeBooking;
        private String rentalStatus;
        private String customerName;
        private String customerEmail;
        private LocalDate rentalStartDate;
        private LocalDate rentalEndDate;
        private int daysLate;
        private java.math.BigDecimal lateFee;
        
        // Getters and Setters
        public Car getCar() { return car; }
        public void setCar(Car car) { this.car = car; }
        public Booking getActiveBooking() { return activeBooking; }
        public void setActiveBooking(Booking activeBooking) { this.activeBooking = activeBooking; }
        public String getRentalStatus() { return rentalStatus; }
        public void setRentalStatus(String rentalStatus) { this.rentalStatus = rentalStatus; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }
        public String getCustomerEmail() { return customerEmail; }
        public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
        public LocalDate getRentalStartDate() { return rentalStartDate; }
        public void setRentalStartDate(LocalDate rentalStartDate) { this.rentalStartDate = rentalStartDate; }
        public LocalDate getRentalEndDate() { return rentalEndDate; }
        public void setRentalEndDate(LocalDate rentalEndDate) { this.rentalEndDate = rentalEndDate; }
        public int getDaysLate() { return daysLate; }
        public void setDaysLate(int daysLate) { this.daysLate = daysLate; }
        public java.math.BigDecimal getLateFee() { return lateFee; }
        public void setLateFee(java.math.BigDecimal lateFee) { this.lateFee = lateFee; }
    }
}