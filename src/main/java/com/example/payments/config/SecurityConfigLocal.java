package com.example.payments.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Profile("local")
@Configuration
public class SecurityConfigLocal {

  @Bean
  SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http
      .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
      .csrf(csrf -> csrf.disable())
      .authorizeHttpRequests(auth -> auth
        .requestMatchers(HttpMethod.POST, "/v1/payments/webhooks/provider").permitAll()
        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()

        // Allow GraphiQL UI + GraphQL endpoint in local dev
        .requestMatchers("/graphiql", "/graphiql/**").permitAll()
        .requestMatchers(HttpMethod.POST, "/graphql").permitAll()
        // (Optional) allow GET /graphql too, though most clients use POST
        .requestMatchers(HttpMethod.GET, "/graphql").permitAll()

        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
        .anyRequest().authenticated()
      )
      // Keep resource server enabled so you can still test auth-protected endpoints locally if you want
      .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));

    return http.build();
  }
}