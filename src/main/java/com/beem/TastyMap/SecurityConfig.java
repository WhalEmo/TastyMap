package com.beem.TastyMap;

import com.beem.TastyMap.redis.RedisRateLimitService;
import com.beem.TastyMap.user.account.service.UserService;
import com.beem.TastyMap.security.servletFilter.RateLimitingFilter;
import com.beem.TastyMap.security.servletFilter.JWTUtill;
import com.beem.TastyMap.security.servletFilter.JwtAuthenticationFilter;
import com.beem.TastyMap.security.token.TokenBlacklistService;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
public class SecurityConfig {
    private final JWTUtill jwtUtil;

    public SecurityConfig(JWTUtill jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public FilterRegistrationBean<RateLimitingFilter> disableRateLimitingFilterAutoRegistration(RateLimitingFilter filter) {
        FilterRegistrationBean<RateLimitingFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, UserService service, RedisRateLimitService rateLimitService, TokenBlacklistService tokenBlacklistService) throws Exception {
        JwtAuthenticationFilter jwtAuthenticationFilter = new JwtAuthenticationFilter(jwtUtil, service, tokenBlacklistService);
        RateLimitingFilter rateLimitingFilter = new RateLimitingFilter(rateLimitService);
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .exceptionHandling(exception -> exception

                        // Authentication yok / JWT geçersiz
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write(
                                    "{\"error\":\"UNAUTHORIZED\",\"message\":\"Kimlik doğrulaması gerekli.\"}"
                            );
                        })

                        // Authentication var ama yetki yok
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write(
                                    "{\"error\":\"FORBIDDEN\",\"message\":\"Bu işlem için yetkiniz yok.\"}"
                            );
                        })
                )
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ASYNC).permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers( "/api/users/**","/auth/**","/places/**","/place-review/**").permitAll()
                        .requestMatchers("/ws/auth/**").permitAll()
                        .requestMatchers( "/api/users/**","/auth/**").permitAll()
                        .requestMatchers("/profile/**").permitAll()
                        .requestMatchers("/uploads/**").permitAll()
                        .requestMatchers("/.well-known/**").permitAll()
                        .requestMatchers("/favicon.ico", "/error").permitAll()
                        .requestMatchers("/api/v1/internal/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/interactions/**").authenticated()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(rateLimitingFilter, jwtAuthenticationFilter.getClass())
                .headers(headers -> {
                            headers.contentSecurityPolicy(csp ->
                                    csp.policyDirectives("default-src 'self'; connect-src 'self' wss://coleman-nonethic-marinda.ngrok-free.dev http://localhost:8081;")

                            );
                            headers.httpStrictTransportSecurity(hsts ->
                                    hsts.includeSubDomains(true).maxAgeInSeconds(31536000)
                            );
                        }
                );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of(
                "http://localhost:8080",
                "http://localhost:8081",
                "https://*.ngrok-free.dev",
                "https://coleman-nonethic-marinda.ngrok-free.dev",
                "https://shaneka-unfactual-shaneka.ngrok-free.dev"
        ));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList(
                "Authorization",
                "Content-Type",
                "Accept",
                "X-Requested-With",
                "X-Client-Type",
                "ngrok-skip-browser-warning",
                "Origin",
                "Upgrade",
                "Connection",
                "Sec-WebSocket-Key",
                "Sec-WebSocket-Version"
        ));

        configuration.setAllowCredentials(true);

        configuration.setExposedHeaders(List.of("Set-Cookie"));

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
