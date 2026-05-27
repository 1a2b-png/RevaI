package com.example.demo.config;

import com.example.demo.service.AchievementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class AchievementInitializer {

    @Autowired
    private AchievementService achievementService;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        achievementService.initializeDefaultAchievements();
    }
}