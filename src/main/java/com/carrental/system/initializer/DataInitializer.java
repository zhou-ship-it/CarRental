package com.carrental.system.initializer;

import com.carrental.system.entity.SecurityQuestion;
import com.carrental.system.entity.User;
import com.carrental.system.repository.SecurityQuestionRepository;
import com.carrental.system.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {
    
    private final SecurityQuestionRepository securityQuestionRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    
    public DataInitializer(SecurityQuestionRepository securityQuestionRepository,
                          UserRepository userRepository,
                          PasswordEncoder passwordEncoder) {
        this.securityQuestionRepository = securityQuestionRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }
    
    @Override
    public void run(String... args) {
        // Initialize default security questions
        if (securityQuestionRepository.count() == 0) {
            SecurityQuestion q1 = new SecurityQuestion();
            q1.setQuestionText("What is your mother's maiden name?");
            securityQuestionRepository.save(q1);
            
            SecurityQuestion q2 = new SecurityQuestion();
            q2.setQuestionText("What was the name of your first pet?");
            securityQuestionRepository.save(q2);
            
            SecurityQuestion q3 = new SecurityQuestion();
            q3.setQuestionText("What city were you born in?");
            securityQuestionRepository.save(q3);
            
            SecurityQuestion q4 = new SecurityQuestion();
            q4.setQuestionText("What is your favorite book?");
            securityQuestionRepository.save(q4);
        }
        
        // Create default admin account
        if (userRepository.count() == 0) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setEmail("admin@carrental.com");
            admin.setFullName("System Administrator");
            admin.setRole("ADMIN");
            admin.setStatus(User.UserStatus.APPROVED);
            userRepository.save(admin);
            
            System.out.println("=== DEFAULT ADMIN CREATED ===");
            System.out.println("Username: admin");
            System.out.println("Password: admin123");
            System.out.println("=============================");
        }
    }
}