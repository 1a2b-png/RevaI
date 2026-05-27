package com.example.demo.controller;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.entity.User;
import com.example.demo.service.UserService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    @Autowired
    private UserService userService;
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String username = request.get("username");
            String password = request.get("password");

            if (username == null || username.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Username cannot be empty");
                return ResponseEntity.badRequest().body(response);
            }
            if (password == null || password.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Password cannot be empty");
                return ResponseEntity.badRequest().body(response);
            }
            if (username.length() > 50) {
                response.put("success", false);
                response.put("message", "Username cannot exceed 50 characters");
                return ResponseEntity.badRequest().body(response);
            }
            
            User user = userService.register(username.trim(), password);
            user.setPassword(null);
            
            response.put("success", true);
            response.put("user", user);
            response.put("token", "mock_token_" + user.getId()); 
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            String errorMessage = e.getMessage();
            if (errorMessage == null || errorMessage.isEmpty()) {
                errorMessage = "Registration failed: " + e.getClass().getSimpleName();
            }
            response.put("message", errorMessage);
            
            return ResponseEntity.status(500).body(response);
        }
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String username = request.get("username");
            String password = request.get("password");
            
            User user = userService.login(username, password);
            
            response.put("success", true);
            response.put("user", user);
            response.put("token", "mock_token_" + user.getId()); 
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            String errorMessage = e.getMessage();
            if (errorMessage == null || errorMessage.isEmpty()) {
                errorMessage = "Login failed: " + e.getClass().getSimpleName();
            }
            response.put("message", errorMessage);
            
            return ResponseEntity.status(500).body(response);
        }
    }
}

