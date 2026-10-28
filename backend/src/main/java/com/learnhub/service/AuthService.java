package com.learnhub.service;

import com.learnhub.domain.Role;
import com.learnhub.domain.User;
import com.learnhub.dto.AuthResponse;
import com.learnhub.dto.LoginRequest;
import com.learnhub.dto.RegisterRequest;
import com.learnhub.dto.UserDto;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.UserRepository;
import com.learnhub.security.AppUserPrincipal;
import com.learnhub.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/** Registration, login and profile lookup. */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            throw ApiException.forbidden("Les comptes administrateur ne peuvent pas être créés par inscription");
        }
        String email = normalize(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("Un compte existe déjà avec cette adresse e-mail");
        }
        User user = new User(email, passwordEncoder.encode(request.password()),
                request.firstName().trim(), request.lastName().trim(), request.role());
        userRepository.save(user);
        return buildResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalize(request.email()))
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                // Same message for unknown email and wrong password: do not reveal which accounts exist.
                .orElseThrow(() -> ApiException.unauthorized("Adresse e-mail ou mot de passe incorrect"));
        if (!user.isEnabled()) {
            throw ApiException.forbidden("Ce compte est désactivé");
        }
        return buildResponse(user);
    }

    @Transactional(readOnly = true)
    public UserDto profile(Long userId) {
        return userRepository.findById(userId)
                .map(UserDto::from)
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable"));
    }

    private AuthResponse buildResponse(User user) {
        JwtService.IssuedToken token = jwtService.issue(AppUserPrincipal.from(user));
        return new AuthResponse(token.token(), token.expiresAt(), UserDto.from(user));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
