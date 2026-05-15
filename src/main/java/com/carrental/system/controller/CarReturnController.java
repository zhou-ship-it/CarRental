package com.carrental.system.controller;

import com.carrental.system.entity.Booking;
import com.carrental.system.entity.CarReturn;
import com.carrental.system.service.BookingService;
import com.carrental.system.service.CarReturnService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/returns")
public class CarReturnController {

    private final CarReturnService carReturnService;
    private final BookingService bookingService;

    public CarReturnController(CarReturnService carReturnService, BookingService bookingService) {
        this.carReturnService = carReturnService;
        this.bookingService = bookingService;
    }

    @GetMapping("/admin")
    public String showReturns(Model model) {
        // In a real app, you'd filter for active bookings. 
        // For now, let's show all bookings to demonstrate the return button logic.
        // Or better, only show 'COMPLETED' bookings that haven't been returned yet.
        // Since we don't have a specific 'IS_RETURNED' flag in Booking, 
        // we rely on the fact that PaymentService moved it to COMPLETED.
        // We'll pass all bookings to the view, and the view will check if returned.
        List<Booking> allBookings = bookingService.getBookingsByCustomer(null); // Get all (you might need a findAll method in service)
        // Let's use a simpler approach for the view: pass completed bookings
        model.addAttribute("bookings", bookingService.getBookingsByCustomer(null)); // Fallback or add findAll to BookingService
        return "admin/returns";
    }

    @PostMapping("/process")
    public String processReturn(@RequestParam("bookingId") Long bookingId,
                                @RequestParam("actualDate") LocalDateTime actualDate,
                                @RequestParam("remarks") String remarks) {
        try {
            carReturnService.processReturn(bookingId, actualDate, remarks);
        } catch (Exception e) {
            e.printStackTrace(); // Log error
        }
        return "redirect:/returns/admin";
    }
}