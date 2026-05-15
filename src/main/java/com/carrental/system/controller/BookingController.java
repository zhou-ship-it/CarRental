package com.carrental.system.controller;

import com.carrental.system.entity.Booking;
import com.carrental.system.entity.Car;
import com.carrental.system.entity.User;
import com.carrental.system.repository.BookingRepository;
import com.carrental.system.repository.CarRepository;
import com.carrental.system.service.BookingService;
import com.carrental.system.service.CarService;
import jakarta.servlet.http.HttpSession;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final CarService carService;
    private final CarRepository carRepository;
    private final BookingRepository bookingRepository;  // Add this

    // Update constructor with all dependencies
    public BookingController(BookingService bookingService, 
                             CarService carService,
                             CarRepository carRepository,
                             BookingRepository bookingRepository) {  // Add here
        this.bookingService = bookingService;
        this.carService = carService;
        this.carRepository = carRepository;
        this.bookingRepository = bookingRepository;  // Add here
    }

    // Customer: Show Available Cars for Booking
    @GetMapping("/new")
    public String showAvailableCars(Model model) {
        // Get ALL non-deleted cars (not filtered by status)
        List<Car> allCars = carRepository.findByDeletedFalse();
        
        System.out.println("=== DEBUG ===");
        System.out.println("Total non-deleted cars: " + allCars.size());
        
        if (allCars.isEmpty()) {
            model.addAttribute("carsWithStatus", new ArrayList<>());
            model.addAttribute("error", "No cars found in the system. Please contact administrator.");
            return "customer/book-car";
        }
        
        List<CarWithBookableStatus> carsWithStatus = new ArrayList<>();
        
        for (Car car : allCars) {
            System.out.println("Processing Car ID: " + car.getId() + 
                             ", Reg: " + car.getRegistrationNumber() + 
                             ", Status: " + car.getStatus());
            
            if (car.getVariant() == null) {
                System.out.println("  SKIP: Variant is null");
                continue;
            }
            
            CarWithBookableStatus status = new CarWithBookableStatus();
            status.setCar(car);
            
            // Check for active rental (booking that is APPROVED or COMPLETED and end date >= today)
            List<Booking> carBookings = bookingRepository.findByCarId(car.getId());
            Booking activeRental = null;
            
            for (Booking b : carBookings) {
                if ((b.getStatus() == Booking.BookingStatus.APPROVED || 
                     b.getStatus() == Booking.BookingStatus.COMPLETED) &&
                    !b.getEndDate().isBefore(LocalDate.now())) {
                    activeRental = b;
                    break;
                }
            }
            
            if (activeRental != null) {
                status.setBookable(false);
                status.setStatusMessage("IN RENTAL");
                status.setStatusColor("danger");
                status.setRentalEndDate(activeRental.getEndDate());
                System.out.println("  -> IN RENTAL until: " + activeRental.getEndDate());
            } else if (car.getStatus() == Car.CarStatus.AVAILABLE) {
                status.setBookable(true);
                status.setStatusMessage("AVAILABLE");
                status.setStatusColor("success");
                System.out.println("  -> AVAILABLE");
            } else {
                status.setBookable(false);
                status.setStatusMessage(car.getStatus().toString());
                status.setStatusColor("secondary");
                System.out.println("  -> " + car.getStatus());
            }
            
            carsWithStatus.add(status);
        }
        
        System.out.println("Final carsWithStatus size: " + carsWithStatus.size());
        model.addAttribute("carsWithStatus", carsWithStatus);
        return "customer/book-car";
    }

 // Inner class for car with booking status
    public static class CarWithBookableStatus {
        private Car car;
        private boolean bookable;
        private String statusMessage;
        private String statusColor;
        private LocalDate rentalEndDate;
        
        public Car getCar() { return car; }
        public void setCar(Car car) { this.car = car; }
        public boolean isBookable() { return bookable; }
        public void setBookable(boolean bookable) { this.bookable = bookable; }
        public String getStatusMessage() { return statusMessage; }
        public void setStatusMessage(String statusMessage) { this.statusMessage = statusMessage; }
        public String getStatusColor() { return statusColor; }
        public void setStatusColor(String statusColor) { this.statusColor = statusColor; }
        public LocalDate getRentalEndDate() { return rentalEndDate; }
        public void setRentalEndDate(LocalDate rentalEndDate) { this.rentalEndDate = rentalEndDate; }
    }

    // Customer: Submit Booking Request
    @PostMapping("/create")
    public String createBooking(@RequestParam("carId") Long carId,
                                @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                                HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";

        try {
            bookingService.createBooking(user.getId(), carId, startDate, endDate);
            redirectAttributes.addFlashAttribute("success", "Booking request submitted successfully!");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/bookings/new";
    }

    // Customer: View My Bookings
    @GetMapping("/my")
    public String myBookings(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";
        
        model.addAttribute("bookings", bookingService.getBookingsByCustomer(user.getId()));
        return "customer/my-bookings";
    }

    // Admin: View Pending Bookings
    @GetMapping("/admin/pending")
    public String adminPendingBookings(Model model) {
        model.addAttribute("bookings", bookingService.getAllPendingBookings());
        return "admin/bookings";
    }

    // Admin: Actions
    @PostMapping("/admin/{id}/approve")
    public String approve(@PathVariable Long id) {
        bookingService.approveBooking(id);
        return "redirect:/bookings/admin/pending";
    }

    @PostMapping("/admin/{id}/reject")
    public String reject(@PathVariable Long id) {
        bookingService.rejectBooking(id);
        return "redirect:/bookings/admin/pending";
    }
    
    @GetMapping("/test-cars")
    @ResponseBody
    public String testCars() {
        List<Car> allCars = carRepository.findAll();
        StringBuilder sb = new StringBuilder();
        sb.append("Total cars in DB: ").append(allCars.size()).append("<br>");
        
        for (Car car : allCars) {
            sb.append("Car ID: ").append(car.getId())
              .append(", Reg: ").append(car.getRegistrationNumber())
              .append(", Status: ").append(car.getStatus())
              .append(", Deleted: ").append(car.getDeleted())
              .append(", Variant: ").append(car.getVariant() != null ? car.getVariant().getModelName() : "NULL")
              .append("<br>");
        }
        return sb.toString();
    }
}