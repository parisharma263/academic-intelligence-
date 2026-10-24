package com.pari.academicintelligence.config;

import com.pari.academicintelligence.security.JwtAccessDeniedHandler;
import com.pari.academicintelligence.security.JwtAuthenticationEntryPoint;
import com.pari.academicintelligence.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationEntryPoint unauthorizedHandler;
    private final JwtAccessDeniedHandler accessDeniedHandler;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .headers(headers -> headers
                        .frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin)
                )
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(unauthorizedHandler)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Static web assets & public views
                        .requestMatchers(
                                "/",
                                "/index.html",
                                "/about.html",
                                "/login.html",
                                "/student.html",
                                "/faculty.html",
                                "/admin.html",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/favicon.ico",
                                "/h2-console/**"
                        ).permitAll()
                        // Public authentication endpoints
                        .requestMatchers("/api/auth/**").permitAll()
                        // Ingestion template is public / faculty / admin
                        .requestMatchers("/api/ingestion/template").permitAll()
                        // Role-secured REST APIs
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/ingestion/**").hasAnyRole("FACULTY", "ADMIN")
                        .requestMatchers("/api/analytics/early-warning-queue").hasAnyRole("FACULTY", "ADMIN")
                        .requestMatchers("/api/analytics/overview").hasAnyRole("FACULTY", "ADMIN")
                        .requestMatchers("/api/analytics/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN")
                        .requestMatchers("/api/students/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN")
                        .requestMatchers("/api/predictions/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN")
                        .requestMatchers("/api/academics/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN")
                        .requestMatchers("/api/attendance/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN")
                        .requestMatchers("/api/backlogs/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN")
                        .requestMatchers("/api/skills/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN")
                        .anyRequest().authenticated()
                );

        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
