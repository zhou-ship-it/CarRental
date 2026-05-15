package com.carrental.system.controller;

import com.carrental.system.entity.User;
import com.carrental.system.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public String dashboard() {
        return "admin/dashboard";
    }

    @GetMapping("/approvals")
    public String pendingApprovals(Model model) {
        model.addAttribute("pendingUsers", userService.getAllPendingUsers());
        return "admin/approvals";
    }

    @PostMapping("/users/{id}/approve")
    public String approveUser(@PathVariable Long id) {
        userService.updateUserStatus(id, User.UserStatus.APPROVED);
        return "redirect:/admin/approvals";
    }

    @PostMapping("/users/{id}/reject")
    public String rejectUser(@PathVariable Long id) {
        userService.updateUserStatus(id, User.UserStatus.REJECTED);
        return "redirect:/admin/approvals";
    }
}