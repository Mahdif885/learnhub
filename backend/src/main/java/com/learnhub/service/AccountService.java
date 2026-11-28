package com.learnhub.service;

import com.learnhub.config.AppProperties;
import com.learnhub.domain.AccountToken;
import com.learnhub.domain.AccountTokenType;
import com.learnhub.domain.User;
import com.learnhub.dto.AuthResponse;
import com.learnhub.dto.UserDto;
import com.learnhub.dto.account.ChangePasswordRequest;
import com.learnhub.dto.account.ProfileRequest;
import com.learnhub.dto.account.ResetPasswordRequest;
import com.learnhub.exception.ApiException;
import com.learnhub.mail.AccountEmails;
import com.learnhub.mail.Email;
import com.learnhub.mail.MailService;
import com.learnhub.repository.AccountTokenRepository;
import com.learnhub.repository.UserRepository;
import com.learnhub.security.AppUserPrincipal;
import com.learnhub.security.JwtService;
import com.learnhub.security.LoginThrottle;
import jakarta.ws.rs.core.Response;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

/**
 * The account owner's side: profile, password change, forgotten password, e-mail verification.
 *
 * <ul>
 *   <li>E-mailed links carry a random token; only its SHA-256 is stored. Verification links last 24 h,
 *       reset links 1 h and work once.</li>
 *   <li>"Forgot password" answers the same way whether the address exists or not, and sends at most
 *       3 links per hour per account.</li>
 *   <li>Changing or resetting the password signs out every other session (see {@link JwtService}).</li>
 * </ul>
 */
@Service
@Transactional
public class AccountService {

    static final Duration VERIFY_VALIDITY = Duration.ofHours(24);
    static final Duration RESET_VALIDITY = Duration.ofHours(1);
    static final int MAX_RESETS_PER_HOUR = 3;
    static final Duration RESEND_DELAY = Duration.ofMinutes(1);

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final AccountTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginThrottle throttle;
    private final MailService mail;
    private final String publicUrl;
    private final boolean requireVerification;

    public AccountService(UserRepository users, AccountTokenRepository tokens, PasswordEncoder passwordEncoder,
                          JwtService jwtService, LoginThrottle throttle, MailService mail, AppProperties properties) {
        this.users = users;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.throttle = throttle;
        this.mail = mail;
        this.publicUrl = properties.mail().publicUrl();
        this.requireVerification = properties.mail().requireVerification();
    }

    /** New accounts must confirm their address before logging in (REQUIRE_EMAIL_VERIFICATION). */
    public boolean verificationRequired() {
        return requireVerification;
    }

    // ------------------------------------------------------------------ e-mail verification

    /** Sends the verification link to a new account (called at sign-up). */
    public void sendVerification(User user) {
        tokens.invalidate(user.getId(), AccountTokenType.VERIFY_EMAIL, Instant.now());
        String token = issue(user, AccountTokenType.VERIFY_EMAIL, VERIFY_VALIDITY);
        Email email = AccountEmails.verification(user.getEmail(), user.getFirstName(), publicUrl + "/verify-email?token=" + token);
        AfterCommit.run(() -> mail.send(email));
    }

    public void resendVerification(AppUserPrincipal principal) {
        User user = user(principal.id());
        if (user.isEmailVerified()) {
            throw ApiException.badRequest("Votre adresse e-mail est déjà confirmée");
        }
        if (tokens.countByUserIdAndTypeAndCreatedAtAfter(user.getId(), AccountTokenType.VERIFY_EMAIL,
                Instant.now().minus(RESEND_DELAY)) > 0) {
            throw new ApiException(Response.Status.TOO_MANY_REQUESTS, "Un e-mail vient d'être envoyé : patientez une minute avant d'en demander un autre");
        }
        sendVerification(user);
    }

    /**
     * Resend from the login or "check your inbox" page, without being logged in. Same answer whether the address
     * has an unconfirmed account or not; at most one e-mail per minute.
     */
    public void resendVerification(String email) {
        users.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT))
                .filter(User::isEnabled)
                .filter(u -> !u.isEmailVerified())
                .filter(u -> tokens.countByUserIdAndTypeAndCreatedAtAfter(u.getId(), AccountTokenType.VERIFY_EMAIL,
                        Instant.now().minus(RESEND_DELAY)) == 0)
                .ifPresent(this::sendVerification);
    }

    public UserDto verifyEmail(String token) {
        AccountToken found = usable(token, AccountTokenType.VERIFY_EMAIL,
                "Ce lien de confirmation n'est plus valable. Connectez-vous pour en recevoir un nouveau.");
        found.setUsedAt(Instant.now());
        User user = found.getUser();
        user.setEmailVerified(true);
        return UserDto.from(user);
    }

    // ------------------------------------------------------------------ forgotten password

    /** Always succeeds from the caller's point of view: it never reveals whether an account exists. */
    public void forgotPassword(String email) {
        users.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT))
                .filter(User::isEnabled)
                .filter(u -> tokens.countByUserIdAndTypeAndCreatedAtAfter(u.getId(), AccountTokenType.RESET_PASSWORD,
                        Instant.now().minus(Duration.ofHours(1))) < MAX_RESETS_PER_HOUR)
                .ifPresent(user -> {
                    String token = issue(user, AccountTokenType.RESET_PASSWORD, RESET_VALIDITY);
                    Email message = AccountEmails.passwordReset(user.getEmail(), user.getFirstName(),
                            publicUrl + "/reset-password?token=" + token);
                    AfterCommit.run(() -> mail.send(message));
                });
    }

    public void resetPassword(ResetPasswordRequest request) {
        AccountToken found = usable(request.token(), AccountTokenType.RESET_PASSWORD,
                "Ce lien de réinitialisation n'est plus valable. Demandez-en un nouveau.");
        User user = found.getUser();
        Instant now = Instant.now();
        tokens.invalidate(user.getId(), AccountTokenType.RESET_PASSWORD, now);
        found.setUsedAt(now);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        // Receiving the link proves the address belongs to the user
        user.setEmailVerified(true);
        throttle.succeeded(user.getEmail());
        Email notice = AccountEmails.passwordChanged(user.getEmail(), user.getFirstName(), publicUrl + "/login");
        AfterCommit.run(() -> mail.send(notice));
    }

    // ------------------------------------------------------------------ profile

    public UserDto updateProfile(AppUserPrincipal principal, ProfileRequest request) {
        User user = user(principal.id());
        user.setFirstName(request.firstName().strip());
        user.setLastName(request.lastName().strip());
        user.setBio(request.bio() == null || request.bio().isBlank() ? null : request.bio().strip());
        return UserDto.from(user);
    }

    /** Returns a new token: the previous ones, this session's included, stop working. */
    public AuthResponse changePassword(AppUserPrincipal principal, ChangePasswordRequest request) {
        User user = user(principal.id());
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("Le mot de passe actuel est incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("Choisissez un mot de passe différent de l'actuel");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        Email notice = AccountEmails.passwordChanged(user.getEmail(), user.getFirstName(), publicUrl + "/login");
        AfterCommit.run(() -> mail.send(notice));
        JwtService.IssuedToken token = jwtService.issue(AppUserPrincipal.from(user));
        return new AuthResponse(token.token(), token.expiresAt(), UserDto.from(user));
    }

    // ------------------------------------------------------------------ tokens

    private String issue(User user, AccountTokenType type, Duration validity) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        AccountToken entity = new AccountToken();
        entity.setUser(user);
        entity.setType(type);
        entity.setTokenHash(hash(token));
        entity.setExpiresAt(Instant.now().plus(validity));
        tokens.save(entity);
        return token;
    }

    private AccountToken usable(String token, AccountTokenType type, String error) {
        return tokens.findByTokenHashAndType(hash(token.strip()), type)
                .filter(t -> t.usable(Instant.now()))
                .orElseThrow(() -> ApiException.badRequest(error));
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private User user(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("Utilisateur introuvable"));
    }
}
