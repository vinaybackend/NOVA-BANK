package com.nova.bank.credit_card.securityConfig;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

@Component
public class CreditCardRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {
    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null) return List.of();
        return roles.stream()
                .flatMap(role -> java.util.stream.Stream.of(
                        (GrantedAuthority) new SimpleGrantedAuthority(role),
                        (GrantedAuthority) new SimpleGrantedAuthority(role.startsWith("ROLE_") ? role.substring(5) : role)))
                .distinct()
                .toList();
    }
}
