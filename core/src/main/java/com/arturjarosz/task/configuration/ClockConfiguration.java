package com.arturjarosz.task.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ClockConfiguration {
    // Dates fall due on calendar days in Poland, where the app is used; the server's own time zone can be behind it
    public static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");

    @Bean
    public Clock clock() {
        return Clock.system(ZONE);
    }
}
