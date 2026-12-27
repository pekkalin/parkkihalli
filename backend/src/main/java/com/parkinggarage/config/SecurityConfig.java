package com.parkinggarage.config;

import com.parkinggarage.web.ApiAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ApiAuthenticationEntryPoint entryPoint)
            throws Exception {
        http
                .authorizeHttpRequests(requests -> requests
                        // The gates are the public part of the application: a driver arriving at
                        // the barrier has no account and should not need one.
                        .requestMatchers("/api/admin/**", "/api/auth/me").authenticated()
                        .anyRequest().permitAll())
                // The session is carried in a cookie, which the browser attaches to cross-site
                // requests too, so CSRF protection has to stay on. The token is published in a
                // readable cookie and echoed back in a header by the frontend. The plain handler
                // is used rather than the XOR one because this API never reflects the token in a
                // response body, which is what the XOR variant defends against.
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        // The gate endpoints are unauthenticated, so there is no session for a
                        // forged request to ride on and nothing for a token to protect. Leaving
                        // them out keeps the public API usable without a token dance.
                        .ignoringRequestMatchers("/api/parking/**"))
                .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
                .exceptionHandling(handling -> handling.authenticationEntryPoint(entryPoint))
                // Authentication happens through /api/auth/login, which answers in the same JSON
                // shape as the rest of the API; the built-in form and basic flows do not.
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}
