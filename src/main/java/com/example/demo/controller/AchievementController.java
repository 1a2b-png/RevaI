package com.example.demo.controller;

import com.example.demo.entity.Achievement;
import com.example.demo.service.AchievementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/achievements")
public class AchievementController {

    @Autowired
    private AchievementService achievementService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllAchievements(@RequestParam Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Achievement> achievements = achievementService.getAllAchievements(userId);
            response.put("success", true);
            response.put("data", achievements);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<Map<String, Object>> getAchievementsByCategory(
            @PathVariable String category,
            @RequestParam Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Achievement> achievements = achievementService.getAchievementsByCategory(userId, category);
            response.put("success", true);
            response.put("data", achievements);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getUserAchievementStats(@RequestParam Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            Map<String, Object> stats = achievementService.getUserAchievementStats(userId);
            response.put("success", true);
            response.put("data", stats);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/check")
    public ResponseEntity<Map<String, Object>> checkAchievements(@RequestParam Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            achievementService.checkAndUnlockAchievements(userId);
            response.put("success", true);
            response.put("message", "Achievement check completed");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/init")
    public ResponseEntity<Map<String, Object>> initializeAchievements() {
        Map<String, Object> response = new HashMap<>();
        try {
            achievementService.initializeDefaultAchievements();
            response.put("success", true);
            response.put("message", "Achievement system initialized");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}