package org.treilly.ejinterviewaircraftturnperformancebackend.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.treilly.ejinterviewaircraftturnperformancebackend.config.props.CorsProperties;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.API_PATH_PATTERN;

@Configuration
@RequiredArgsConstructor
public class CorsConfig implements WebMvcConfigurer {

    private final CorsProperties corsProperties;

    @Override
    public void addCorsMappings(final CorsRegistry registry) {
        registry.addMapping(API_PATH_PATTERN)
                .allowedOrigins(corsProperties.getAllowedOrigins().toArray(String[]::new))
                .allowedMethods(HttpMethod.GET.name());
    }
}
