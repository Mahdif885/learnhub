package com.learnhub.service;

import com.learnhub.security.LoginThrottle;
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

/**
 * Registration, login and profile lookup. New accounts get an e-mail verification link; failed logins are
 * counted by {@link LoginThrottle}.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginThrottle throttle;
    private final AccountService accounts;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       LoginThrottle throttle, AccountService accounts) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.throttle = throttle;
        this.accounts = accounts;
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
        if (accounts.verificationRequired()) {
            // No account yet: it is created when the e-mailed link is clicked
            accounts.startRegistration(email, passwordEncoder.encode(request.password()),
                    request.firstName().trim(), request.lastName().trim(), request.role());
            return AuthResponse.pendingVerification();
        }
        User user = new User(email, passwordEncoder.encode(request.password()),
                request.firstName().trim(), request.lastName().trim(), request.role());
        user.setEmailVerified(false);
        userRepository.save(user);
        accounts.sendVerification(user);
        return buildResponse(user);
    }

    /** @param address the caller's IP address, for the per-address limit (may be null) */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request, String address) {
        String email = normalize(request.email());
        throttle.check(email, address);
        User user = userRepository.findByEmailIgnoreCase(email)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElse(null);
        if (user == null) {
            // A sign-up waiting for its confirmation: say so (with the right password only), so the page can resend
            if (accounts.pendingMatches(email, request.password())) {
                throw new ApiException(jakarta.ws.rs.core.Response.Status.FORBIDDEN,
                        "Votre compte n'est pas encore créé : cliquez sur le lien de confirmation que nous vous avons envoyé.",
                        "EMAIL_NOT_VERIFIED");
            }
            throttle.failed(email, address);
            // Same message for unknown email and wrong password: do not reveal which accounts exist.
            throw ApiException.unauthorized("Adresse e-mail ou mot de passe incorrect");
        }
        if (!user.isEnabled()) {
            throw ApiException.forbidden("Ce compte est désactivé");
        }
        if (accounts.verificationRequired() && !user.isEmailVerified()) {
            throw new ApiException(jakarta.ws.rs.core.Response.Status.FORBIDDEN,
                    "Confirmez d'abord votre adresse e-mail : cliquez sur le lien que nous vous avons envoyé.", "EMAIL_NOT_VERIFIED");
        }
        throttle.succeeded(email);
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
