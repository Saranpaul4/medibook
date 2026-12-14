package com.medibook.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AppConfig {

    /**
     * Injecting a Clock (instead of calling LocalDateTime.now() directly)
     * lets unit tests freeze time and test "past booking" rules reliably.
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
