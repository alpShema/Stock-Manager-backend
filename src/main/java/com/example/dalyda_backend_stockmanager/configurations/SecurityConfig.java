package com.example.dalyda_backend_stockmanager.configurations;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
@EnableMethodSecurity
public class SecurityConfig {

    private static final String ROLE_ADMIN       = "ADMIN";
    private static final String ROLE_USER        = "USER";
    private static final String ROLE_SUPER_ADMIN = "SUPER_ADMIN";

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final AuthenticationProvider authenticationProvider;
    private final AuthenticationEntryPoint jwtAuthEntryPoint;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AccessDeniedHandler accessDeniedHandler) throws Exception {
        http.csrf(csrf -> csrf.disable());
        http.cors(cors -> cors.configurationSource(corsConfigurationSource()));

        http.authorizeHttpRequests(auth -> auth
            .requestMatchers("/v3/api-docs/**", "/v2/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/webjars/**").permitAll()
            .requestMatchers("/test/**").permitAll()
            .requestMatchers("/api/v1/auth/login").permitAll()
            .requestMatchers("/api/v1/user/password/forgot").permitAll()
            .requestMatchers("/api/v1/user/password/change").authenticated()
            .requestMatchers("/api/v1/auth/logout").authenticated()
            .requestMatchers("/api/v1/user/**").hasAnyAuthority(ROLE_ADMIN, ROLE_SUPER_ADMIN)
            .requestMatchers("/api/v1/stock/**").hasAnyAuthority(ROLE_ADMIN, ROLE_USER, ROLE_SUPER_ADMIN)
            .requestMatchers("/api/v1/sales/**").hasAnyAuthority(ROLE_ADMIN, ROLE_USER, ROLE_SUPER_ADMIN)
            .requestMatchers("/api/v1/debt/**").hasAnyAuthority(ROLE_ADMIN, ROLE_USER, ROLE_SUPER_ADMIN)
            .requestMatchers("/api/v1/advance/**").hasAnyAuthority(ROLE_ADMIN, ROLE_USER, ROLE_SUPER_ADMIN)
            .requestMatchers("/api/v1/till/**").hasAnyAuthority(ROLE_ADMIN, ROLE_USER, ROLE_SUPER_ADMIN)
            .anyRequest().authenticated()
        );

        http.exceptionHandling(ex -> ex
            .authenticationEntryPoint(jwtAuthEntryPoint)
            .accessDeniedHandler(accessDeniedHandler)
        );

        http.sessionManagement(session -> session
            .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
        );

        http.authenticationProvider(authenticationProvider);
        http.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true); // required to send cookies / Authorization header cross-origin

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config); // apply to all endpoints
        return source;
    }
}
