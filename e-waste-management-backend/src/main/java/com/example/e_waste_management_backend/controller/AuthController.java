package com.example.e_waste_management_backend.controller;

import com.example.e_waste_management_backend.dto.UserDTO;
import com.example.e_waste_management_backend.dto.LoginDTO;
import com.example.e_waste_management_backend.entity.GoogleUser;
import com.example.e_waste_management_backend.entity.PendingUser;
import com.example.e_waste_management_backend.entity.User;
import com.example.e_waste_management_backend.repository.GoogleUserRepository;
import com.example.e_waste_management_backend.repository.PendingUserRepository;
import com.example.e_waste_management_backend.repository.UserRepository;
import com.example.e_waste_management_backend.service.AuthServiceImpl;
import com.example.e_waste_management_backend.service.TestService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.CompletableFuture;


import java.time.LocalDateTime;
//http://localhost:8081/oauth2/authorization/google

@RestController
@CrossOrigin("http://localhost:5173")
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthServiceImpl authService;

    @Autowired
    private PendingUserRepository pendingRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestService testService;

    @Autowired
    private GoogleUserRepository googleUserRepository;


    @GetMapping("/google-success")
    public String googleSuccess(@AuthenticationPrincipal OAuth2User principal) {

        String email = principal.getAttribute("email");

        googleUserRepository.findByEmail(email)
                .orElseGet(() -> {
                    GoogleUser user = new GoogleUser();
                    user.setEmail(email);
                    user.setVerified(true);
                    return googleUserRepository.save(user);
                });

        return "Google Login Successful 🎉";
    }

    @GetMapping("/testing")
    public String testing(){
        return "Testing";
    }

    @GetMapping("/test")
    public CompletableFuture<String> test() {
        return testService.longProcess();
    }

    @PostMapping("/register")
    public String register(@Valid @RequestBody UserDTO dto) {
        return authService.register(dto);
    }

    @PostMapping("/verify-otp")
    public String verifyOtp(
            @RequestParam String email,
            @RequestParam String otp) {

        PendingUser pending = pendingRepo.findByEmail(email)
                .orElse(null);

        if (pending == null) {
            return "OTP not found. Please register again";
        }

        if (pending.getExpiryTime().isBefore(LocalDateTime.now())) {
            return "OTP expired. Please register again";
        }

        if (!pending.getOtp().equals(otp)) {
            return "Invalid OTP";
        }

        User user = new User();
        user.setName(pending.getName());
        user.setEmail(pending.getEmail());
        user.setPassword(pending.getPassword());
        user.setVerified(true);

        userRepository.save(user);
        pendingRepo.delete(pending);

        return "Registration successful ";
    }
    @PostMapping("/login")
    public String login(@Valid @RequestBody LoginDTO dto) {

        User user = userRepository.findByEmail(dto.getEmail())
                .orElse(null);

        if (user == null) {
            return "User not found";
        }

        if (!user.isVerified()) {
            return "Please verify OTP before login";
        }

        boolean passwordMatch = passwordEncoder.matches(
                dto.getPassword(),
                user.getPassword()
        );

        if (!passwordMatch) {
            return "Invalid password";
        }

        return "Login successful";
    }

}
