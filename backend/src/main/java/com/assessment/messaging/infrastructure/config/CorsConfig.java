package com.assessment.messaging.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// browsers block cross-origin fetch() by default (frontend on :5173, backend on :8067) --
// this is the REST-side equivalent of WebSocketConfig's setAllowedOrigins("*"), which
// only covers the /ws endpoint, not the REST controllers
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:5173")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }
}
