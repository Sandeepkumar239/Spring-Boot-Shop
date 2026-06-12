package com.interviewprep.shop.service;

import com.interviewprep.shop.config.AppProperties;
import com.interviewprep.shop.dto.AuthDtos;
import com.interviewprep.shop.entity.Customer;
import com.interviewprep.shop.exception.BusinessException;
import com.interviewprep.shop.repository.CustomerRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final CustomerRepository customers;
    private final AuthenticationManager authManager;
    private final JwtEncoder jwtEncoder;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties props;

    public AuthService(CustomerRepository customers,
                       AuthenticationManager authManager,
                       JwtEncoder jwtEncoder,
                       PasswordEncoder passwordEncoder,
                       AppProperties props) {
        this.customers = customers;
        this.authManager = authManager;
        this.jwtEncoder = jwtEncoder;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
    }

    @Transactional
    public AuthDtos.TokenResponse register(AuthDtos.RegisterRequest req) {
        if (customers.existsByEmail(req.email())) {
            throw new BusinessException("Email already registered");
        }
        Customer c = customers.save(new Customer(
                req.name(),
                req.email(),
                passwordEncoder.encode(req.password()),
                Customer.Role.USER));
        return issueToken(c.getEmail(), List.of(c.getRole().name()));
    }

    public AuthDtos.TokenResponse login(AuthDtos.LoginRequest req) {
        Authentication auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email(), req.password()));
        List<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(a -> a.startsWith("ROLE_") ? a.substring(5) : a)
                .toList();
        return issueToken(auth.getName(), roles);
    }

    private AuthDtos.TokenResponse issueToken(String subject, List<String> roles) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(props.jwt().issuer())
                .issuedAt(now)
                .expiresAt(now.plus(props.jwt().ttl()))
                .subject(subject)
                .claim("roles", roles)
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(() -> "HS256").build(), claims)).getTokenValue();
        return new AuthDtos.TokenResponse(token, props.jwt().ttlSeconds(),
                roles.isEmpty() ? "USER" : roles.get(0));
    }
}
