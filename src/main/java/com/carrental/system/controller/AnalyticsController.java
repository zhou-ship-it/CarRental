package com.carrental.system.controller;

import com.carrental.system.entity.Booking;
import com.carrental.system.entity.Car;
import com.carrental.system.entity.User;
import com.carrental.system.repository.BookingRepository;
import com.carrental.system.repository.CarRepository;
import com.carrental.system.repository.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
public class AnalyticsController {

    private final BookingRepository bookingRepository;
    private final CarRepository carRepository;
    private final UserRepository userRepository;

    public AnalyticsController(BookingRepository bookingRepository, 
                               CarRepository carRepository,
                               UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.carRepository = carRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/bookings")
    public Map<String, Long> getBookingStats() {
        List<Booking> all = bookingRepository.findAll();
        Map<String, Long> stats = new HashMap<>();
        stats.put("PENDING", all.stream().filter(b -> b.getStatus() == Booking.BookingStatus.PENDING).count());
        stats.put("APPROVED", all.stream().filter(b -> b.getStatus() == Booking.BookingStatus.APPROVED).count());
        stats.put("COMPLETED", all.stream().filter(b -> b.getStatus() == Booking.BookingStatus.COMPLETED).count());
        stats.put("REJECTED", all.stream().filter(b -> b.getStatus() == Booking.BookingStatus.REJECTED).count());
        return stats;
    }

    @GetMapping("/overview")
    @ResponseBody
    public Map<String, Object> getOverviewStats() {
        Map<String, Object> stats = new HashMap<>();
        try {
            stats.put("totalCustomers", userRepository.count());
            stats.put("activeRentals", carRepository.countByStatus(Car.CarStatus.RENTED));
            stats.put("pendingApprovals", userRepository.countByStatus(User.UserStatus.PENDING));
            stats.put("todayReturns", getTodayReturnsCount());
        } catch (Exception e) {
            stats.put("totalCustomers", 0);
            stats.put("activeRentals", 0);
            stats.put("pendingApprovals", 0);
            stats.put("todayReturns", 0);
        }
        return stats;
    }

    @GetMapping("/activity/recent")
    @ResponseBody
    public List<Map<String, String>> getRecentActivity() {
        List<Map<String, String>> activities = new ArrayList<>();
        
        try {
            // Get recent bookings
            List<Booking> recentBookings = bookingRepository.findTop10ByOrderByIdDesc();
            for (Booking b : recentBookings) {
                Map<String, String> act = new HashMap<>();
                act.put("icon", "bi-calendar-plus");
                act.put("color", "text-primary");
                
                String statusEmoji = "";
                switch (b.getStatus()) {
                    case PENDING:
                        statusEmoji = "🟡";
                        break;
                    case APPROVED:
                        statusEmoji = "🟢";
                        break;
                    case REJECTED:
                        statusEmoji = "🔴";
                        break;
                    case COMPLETED:
                        statusEmoji = "✅";
                        break;
                }
                
                String customerName = b.getCustomer() != null ? b.getCustomer().getFullName() : "Unknown";
                act.put("message", statusEmoji + " Booking #" + b.getId() + " by " + customerName + " - Status: " + b.getStatus());
                
                String time = b.getStartDate() != null ? b.getStartDate().toString() : "Recent";
                act.put("time", time);
                activities.add(act);
            }
            
            // If no bookings, add sample data
            if (activities.isEmpty()) {
                Map<String, String> act1 = new HashMap<>();
                act1.put("icon", "bi-info-circle");
                act1.put("color", "text-secondary");
                act1.put("message", "No recent bookings. Bookings will appear here.");
                act1.put("time", "Now");
                activities.add(act1);
            }
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("icon", "bi-exclamation-triangle");
            error.put("color", "text-danger");
            error.put("message", "Unable to load activity: " + e.getMessage());
            error.put("time", "Now");
            activities.add(error);
        }
        
        return activities;
    }

    private long getTodayReturnsCount() {
        LocalDate today = LocalDate.now();
        List<Booking> bookings = bookingRepository.findAll();
        return bookings.stream()
                .filter(b -> b.getStatus() == Booking.BookingStatus.COMPLETED)
                .filter(b -> b.getEndDate() != null && b.getEndDate().equals(today))
                .count();
    }
}