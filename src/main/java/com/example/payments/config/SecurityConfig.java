package com.example.payments.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Profile("!test & !local")
@Configuration
public class SecurityConfig {

  @Bean
  SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http
      // APIs are typically stateless
      .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

      // Disable CSRF for stateless APIs (important for POSTs like /graphql)
      .csrf(csrf -> csrf.disable())

      // Authorization rules
      .authorizeHttpRequests(auth -> auth
        // Public webhook endpoint
        .requestMatchers(HttpMethod.POST, "/v1/payments/webhooks/provider").permitAll()

        // Actuator health can be public (optional)
        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()

        // If you want GraphiQL open in local dev only, keep it permitAll for now
        .requestMatchers("/graphiql", "/graphiql/**").permitAll()
        .requestMatchers(
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs/**"
          ).permitAll()
        // Everything else requires JWT
        .anyRequest().authenticated()
      )

      // JWT Resource Server
      .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));

    return http.build();
  }
}