package com.carrental.system.service;

import com.carrental.system.entity.SecurityQuestion;
import com.carrental.system.entity.User;
import com.carrental.system.entity.UserSecurityAnswer;
import com.carrental.system.repository.SecurityQuestionRepository;
import com.carrental.system.repository.UserRepository;
import com.carrental.system.repository.UserSecurityAnswerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserSecurityAnswerRepository answerRepository;
 // Add field
    private final SecurityQuestionRepository questionRepository;

    // Define a folder to store license images
    private final String UPLOAD_DIR = "uploads/licenses/";

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, 
            UserSecurityAnswerRepository answerRepository, SecurityQuestionRepository questionRepository) {
this.userRepository = userRepository;
this.passwordEncoder = passwordEncoder;
this.answerRepository = answerRepository;
this.questionRepository = questionRepository;
}

    @Transactional
    public User registerUser(User user, MultipartFile licenseFile) {
        // 1. Check for duplicates
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new RuntimeException("Username already exists");
        }
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        // 2. Encode password
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        // 3. Set initial status and role
        user.setStatus(User.UserStatus.PENDING);
        user.setRole("CUSTOMER");

        // 4. Handle License Upload
        if (licenseFile != null && !licenseFile.isEmpty()) {
            try {
                String fileName = UUID.randomUUID().toString() + "_" + licenseFile.getOriginalFilename();
                Path uploadPath = Paths.get(UPLOAD_DIR);
                if (!Files.exists(uploadPath)) {
                    Files.createDirectories(uploadPath);
                }
                Path filePath = uploadPath.resolve(fileName);
                Files.copy(licenseFile.getInputStream(), filePath);
                user.setLicenseImageUrl(fileName); // Store filename, not full path
            } catch (IOException e) {
                throw new RuntimeException("Failed to upload license image", e);
            }
        }

        return userRepository.save(user);
    }

    public User login(String username, String password) {
        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (passwordEncoder.matches(password, user.getPassword())) {
                if (user.getStatus() != User.UserStatus.APPROVED) {
                    throw new RuntimeException("Account is " + user.getStatus().toString() + ". Awaiting approval.");
                }
                return user;
            }
        }
        return null; // Invalid credentials
    }

    public List<User> getAllPendingUsers() {
        return userRepository.findByStatus(User.UserStatus.PENDING);
    }

 // Inside UserService.java

    @Transactional
    public void updateUserStatus(Long userId, User.UserStatus status) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setStatus(status);
            userRepository.save(user);
        }
    }

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }
    
    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }
    
    @Transactional
    public void saveSecurityAnswers(User user, Map<Long, String> answersMap) {
        for (Map.Entry<Long, String> entry : answersMap.entrySet()) {
            if (entry.getValue() != null && !entry.getValue().isEmpty()) {
                UserSecurityAnswer answer = new UserSecurityAnswer();
                answer.setUser(user);
                SecurityQuestion q = questionRepository.findById(entry.getKey())
                        .orElseThrow(() -> new RuntimeException("Question not found"));
                answer.setQuestion(q);
                answer.setAnswerHash(passwordEncoder.encode(entry.getValue()));
                answerRepository.save(answer);
            }
        }
    }

    public void resetPassword(String username, Map<Long, String> providedAnswers, String newPassword) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        List<UserSecurityAnswer> storedAnswers = answerRepository.findByUser(user);
        if (storedAnswers.isEmpty()) throw new RuntimeException("No security questions set.");

        for (UserSecurityAnswer stored : storedAnswers) {
            String provided = providedAnswers.get(stored.getQuestion().getId());
            if (provided == null || !passwordEncoder.matches(provided, stored.getAnswerHash())) {
                throw new RuntimeException("Security answers did not match.");
            }
        }
        
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }
}