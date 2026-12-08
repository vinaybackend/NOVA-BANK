package com.nova.bank.credit_card.securityConfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class CreditCardSecurityConfig {
    private final CreditCardRoleConverter roleConverter;

    public CreditCardSecurityConfig(CreditCardRoleConverter roleConverter) {
        this.roleConverter = roleConverter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/**", "/api/v1/credit/active/product").permitAll()
                .requestMatchers("/api/v1/credit-card/applications").hasAnyAuthority("CUSTOMER", "BRANCH_MANAGER", "BRANCH_ADMIN", "ADMIN", "KYC_OFFICER")
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> {
                JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
                converter.setJwtGrantedAuthoritiesConverter(roleConverter);
                jwt.jwtAuthenticationConverter(converter);
            }));
        return http.build();
    }
}
