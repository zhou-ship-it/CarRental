package com.carrental.system.controller;

import com.carrental.system.entity.Booking;
import com.carrental.system.entity.User;
import com.carrental.system.service.BookingService;
import com.carrental.system.service.PaymentService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final BookingService bookingService;

    public PaymentController(PaymentService paymentService, BookingService bookingService) {
        this.paymentService = paymentService;
        this.bookingService = bookingService;
    }

    // Customer: View pending payments
    @GetMapping("/my")
    public String myPayments(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";

        // Show bookings that are APPROVED but not yet paid (Status logic varies, 
        // but here we assume 'APPROVED' needs payment. In Step 6.1 we moved to COMPLETED on pay).
        // If your Booking logic treats 'APPROVED' as 'Pending Payment', list them here.
        List<Booking> bookings = bookingService.getBookingsByCustomer(user.getId());
        model.addAttribute("bookings", bookings);
        return "customer/my-payments";
    }

    // Customer: Simulate Payment
    @PostMapping("/pay/{id}")
    public String pay(@PathVariable Long id, HttpSession session, Model model) {
        try {
            // Simulate a transaction ID (e.g., from Stripe)
            String fakeTransactionId = "STRIPE_" + System.currentTimeMillis();
            paymentService.processPayment(id, fakeTransactionId);
            model.addAttribute("success", "Payment successful! Car is now yours.");
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
        }
        return myPayments(session, model);
    }
}