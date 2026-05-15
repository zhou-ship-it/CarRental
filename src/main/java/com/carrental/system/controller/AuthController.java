package com.carrental.system.controller;

import com.carrental.system.entity.User;
import com.carrental.system.repository.SecurityQuestionRepository;
import com.carrental.system.repository.UserSecurityAnswerRepository;
import com.carrental.system.service.UserService;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.carrental.system.repository.UserSecurityAnswerRepository;
@Controller
public class AuthController {

    private final UserService userService;

 // Inject Question Repository
    private final SecurityQuestionRepository questionRepository;
    private final UserSecurityAnswerRepository answerRepository; // Add this

    // Update constructor
    public AuthController(UserService userService, 
                         SecurityQuestionRepository questionRepository,
                         UserSecurityAnswerRepository answerRepository) {
        this.userService = userService;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
    }

 // Add this to AuthController.java

    @GetMapping("/")
    public String root() {
        return "redirect:/login";
    }
    @GetMapping("/login")
    public String showLogin() {
        return "login";
    }

    @PostMapping("/login")  // Must be exactly "/login"
    public String login(@RequestParam String username, 
                        @RequestParam String password, 
                        HttpSession session, 
                        Model model) {
        try {
            User user = userService.login(username, password);
            if (user != null) {
                session.setAttribute("user", user);
                if ("ADMIN".equals(user.getRole())) {
                    return "redirect:/admin/dashboard";
                } else {
                    return "redirect:/customer/dashboard";
                }
            } else {
                model.addAttribute("error", "Invalid credentials");
                return "login";
            }
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            return "login";
        }
    }

    @GetMapping("/signup")
    public String showSignup(Model model) {
        model.addAttribute("user", new User());
        model.addAttribute("questions", questionRepository.findAll());
        return "signup";
    }

    @PostMapping("/signup")
    public String signup(@RequestParam Map<String, String> allParams,
                         @RequestParam("licenseFile") MultipartFile licenseFile,
                         Model model) {
        try {
            User newUser = new User();
            newUser.setUsername(allParams.get("username"));
            newUser.setPassword(allParams.get("password"));
            newUser.setEmail(allParams.get("email"));
            newUser.setFullName(allParams.get("fullName"));
            
            userService.registerUser(newUser, licenseFile);
            
            // Save answers (keys are "answer-1", "answer-2" etc.)
            Map<Long, String> answers = new HashMap<>();
            for (Map.Entry<String, String> entry : allParams.entrySet()) {
                if (entry.getKey().startsWith("answer-")) {
                    Long qId = Long.parseLong(entry.getKey().substring(7));
                    answers.put(qId, entry.getValue());
                }
            }
            userService.saveSecurityAnswers(newUser, answers);
            
            return "redirect:/login?registered=true";
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("questions", questionRepository.findAll());
            return "signup";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
    
    // Password Reset Endpoints
    @GetMapping("/reset")
    public String showReset() {
        return "reset-password";
    }

    @PostMapping("/reset/questions")
    public String showResetForm(@RequestParam String username, Model model) {
        try {
            Optional<User> userOpt = userService.getUserByUsername(username);
            
            if (userOpt.isEmpty()) {
                model.addAttribute("error", "User not found");
                return "reset-password";
            }
            
            User user = userOpt.get();
            model.addAttribute("questions", answerRepository.findByUser(user));
            model.addAttribute("username", username);
            return "reset-verify";
        } catch (Exception e) {
            model.addAttribute("error", "User not found");
            return "reset-password";
        }
    }

    @PostMapping("/reset/verify")
    public String processReset(@RequestParam String username,
                               @RequestParam Map<String, String> allParams,
                               Model model) {
        try {
            Map<Long, String> answers = new HashMap<>();
            for (Map.Entry<String, String> entry : allParams.entrySet()) {
                if (entry.getKey().startsWith("answer-")) {
                    Long qId = Long.parseLong(entry.getKey().substring(7));
                    answers.put(qId, entry.getValue());
                }
            }
            userService.resetPassword(username, answers, allParams.get("newPassword"));
            return "redirect:/login?reset=true";
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            return "reset-verify";
        }
    }
}