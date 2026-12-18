package com.example.demo.Services;

import com.example.demo.Dtos.Auth.AuthLoginRequestDto;
import com.example.demo.Dtos.Auth.AuthRegisterRequestDto;
import com.example.demo.Models.MovementEntityType;
import com.example.demo.Models.PasswordResetStatus;
import com.example.demo.Models.PasswordResetToken;
import com.example.demo.Models.User;
import com.example.demo.Repositories.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class AuthService {

    public static final int RESET_TOKEN_MINUTES = 30;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @PersistenceContext
    private EntityManager em;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired(required = false)
    private EmailService emailService;

    @Autowired(required = false)
    private StateMovementService movementService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(AuthRegisterRequestDto registerRequest) {
        return register(registerRequest, null);
    }

    @Transactional
    public User register(AuthRegisterRequestDto registerRequest, String baseUrl) {
        validateRegisterRequest(registerRequest);

        if (userRepository.existsByEmailAndDeletedFalse(registerRequest.getEmail())) {
            throw new IllegalArgumentException("El email ya está registrado");
        }

        if (userRepository.existsByUsernameAndDeletedFalse(registerRequest.getUsername())) {
            throw new IllegalArgumentException("El nombre de usuario ya está en uso");
        }

        validatePasswordPolicy(registerRequest.getPassword());
        String encodedPassword = passwordEncoder.encode(registerRequest.getPassword());

        User newUser = new User(
                registerRequest.getFirstName(),
                registerRequest.getLastName(),
                registerRequest.getBirthDate(),
                registerRequest.getUsername(),
                registerRequest.getEmail(),
                encodedPassword
        );

        User saved = userRepository.saveAndFlush(newUser);
        if (emailService != null) {
            emailService.sendWelcomeEmail(saved, baseUrl);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public User authenticate(AuthLoginRequestDto loginRequest) {
        if (loginRequest.getEmail() == null || loginRequest.getEmail().isBlank()) {
            throw new IllegalArgumentException("Debes ingresar un email");
        }
        if (loginRequest.getPassword() == null || loginRequest.getPassword().isBlank()) {
            throw new IllegalArgumentException("Debes ingresar una contraseña");
        }

        User user = userRepository.findByEmailAndDeletedFalse(loginRequest.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Las credenciales no son válidas"));

        if (!user.isEnabled()) {
            throw new IllegalStateException("La cuenta está deshabilitada");
        }

        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Las credenciales no son válidas");
        }

        return user;
    }

    @Transactional
    public User updateProfile(Long userId, String newUsername) {
        User user = userRepository.findByIdAndDeletedFalse(userId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el usuario."));

        if (isBlank(newUsername) || newUsername.length() > 40) {
            throw new IllegalArgumentException("El nombre de usuario no puede estar vacío.");
        }
        if (!newUsername.equals(user.getUsername())
                && userRepository.existsByUsernameAndDeletedFalse(newUsername)) {
            throw new IllegalArgumentException("Ese nombre de usuario ya está en uso.");
        }

        user.setUsername(newUsername);
        return userRepository.save(user);
    }

    private void validateRegisterRequest(AuthRegisterRequestDto registerRequest) {
        Objects.requireNonNull(registerRequest, "La solicitud de registro es obligatoria");

        if (isBlank(registerRequest.getFirstName()) || registerRequest.getFirstName().length() > 80) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        if (isBlank(registerRequest.getLastName()) || registerRequest.getLastName().length() > 80) {
            throw new IllegalArgumentException("El apellido es obligatorio");
        }
        LocalDate birthDate = registerRequest.getBirthDate();
        if (birthDate == null || birthDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de nacimiento es obligatoria");
        }
        if (isBlank(registerRequest.getUsername()) || registerRequest.getUsername().length() > 40) {
            throw new IllegalArgumentException("El nombre de usuario es obligatorio");
        }
        if (isBlank(registerRequest.getEmail()) || !registerRequest.getEmail().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || registerRequest.getEmail().length() > 254) {
            throw new IllegalArgumentException("El email es obligatorio");
        }
        if (isBlank(registerRequest.getPassword())) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Transactional
    public void updatePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findByIdAndDeletedFalse(userId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el usuario."));

        if (currentPassword == null || currentPassword.isBlank()) {
            throw new IllegalArgumentException("Debes ingresar tu contraseña actual.");
        }
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("La contraseña actual no es correcta.");
        }
        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("Debes ingresar la nueva contraseña.");
        }

        validatePasswordPolicy(newPassword);

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public Optional<User> getUserById(Long userId) {
        return userRepository.findByIdAndDeletedFalse(userId);
    }

    @Transactional(readOnly = true)
    public User verifyEmailForPasswordReset(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Debes ingresar el email asociado a tu cuenta.");
        }
        User user = userRepository.findByEmailAndDeletedFalse(email.trim())
                .orElseThrow(() -> new IllegalArgumentException("No encontramos ninguna cuenta asociada a ese email."));
        if (!user.isEnabled()) {
            throw new IllegalStateException("La cuenta asociada a ese email está deshabilitada.");
        }
        return user;
    }

    /**
     * Genera un token temporal de 30 minutos y un solo uso, cancela tokens pendientes previos,
     * registra el movimiento en state_movements y envía el correo con el enlace de recuperación.
     */
    @Transactional
    public PasswordResetToken requestPasswordResetEmail(String email, String baseUrl) {
        User user = verifyEmailForPasswordReset(email);

        List<PasswordResetToken> previousPending = em.createQuery(
                "select t from PasswordResetToken t where t.deleted=false and t.user.id=:u and t.status=:st",
                PasswordResetToken.class
        ).setParameter("u", user.getId()).setParameter("st", PasswordResetStatus.PENDING).getResultList();

        for (PasswordResetToken old : previousPending) {
            String prev = old.getStatus().name();
            old.markCancelled();
            if (movementService != null) {
                movementService.record(
                        MovementEntityType.PASSWORD_RESET,
                        old.getId(),
                        "Recuperación @" + user.getUsername(),
                        prev,
                        old.getStatus().name(),
                        user,
                        "Enlace anterior anulado por nueva solicitud de recuperación"
                );
            }
        }

        byte[] randomBytes = new byte[24];
        SECURE_RANDOM.nextBytes(randomBytes);
        String tokenStr = HexFormat.of().formatHex(randomBytes);

        PasswordResetToken resetToken = new PasswordResetToken(
                tokenStr,
                user,
                LocalDateTime.now().plusMinutes(RESET_TOKEN_MINUTES)
        );
        em.persist(resetToken);
        em.flush();

        if (movementService != null) {
            movementService.record(
                    MovementEntityType.PASSWORD_RESET,
                    resetToken.getId(),
                    "Recuperación @" + user.getUsername(),
                    null,
                    resetToken.getStatus().name(),
                    user,
                    "Correo de recuperación enviado a " + user.getEmail() + " (válido por 30 min)"
            );
        }

        if (emailService != null) {
            emailService.sendPasswordResetEmail(user, tokenStr, baseUrl);
        }
        return resetToken;
    }

    @Transactional
    public PasswordResetToken validateResetToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("El enlace de recuperación no es válido.");
        }
        List<PasswordResetToken> rows = em.createQuery(
                "select t from PasswordResetToken t join fetch t.user where t.deleted=false and t.token=:tok",
                PasswordResetToken.class
        ).setParameter("tok", rawToken.trim()).getResultList();

        if (rows.isEmpty()) {
            throw new IllegalArgumentException("El enlace de recuperación no existe o no es válido.");
        }
        PasswordResetToken resetToken = rows.get(0);
        if (resetToken.getStatus() != PasswordResetStatus.PENDING) {
            throw new IllegalStateException("Este enlace de recuperación ya fue utilizado o reemplazado. Solicitá uno nuevo.");
        }
        if (resetToken.isExpired()) {
            String prev = resetToken.getStatus().name();
            resetToken.markExpired();
            if (movementService != null) {
                movementService.record(
                        MovementEntityType.PASSWORD_RESET,
                        resetToken.getId(),
                        "Recuperación @" + resetToken.getUser().getUsername(),
                        prev,
                        resetToken.getStatus().name(),
                        resetToken.getUser(),
                        "Enlace de recuperación vencido tras superar los 30 minutos"
                );
            }
            throw new IllegalStateException("El enlace de recuperación expiró. Solicitá uno nuevo.");
        }
        return resetToken;
    }

    @Transactional
    public User resetPasswordWithToken(String rawToken, String newPassword, String confirmPassword) {
        PasswordResetToken resetToken = validateResetToken(rawToken);
        em.lock(resetToken, LockModeType.PESSIMISTIC_WRITE);

        User user = resetToken.getUser();
        if (!user.isEnabled() || user.isDeleted()) {
            throw new IllegalStateException("La cuenta asociada no está disponible.");
        }
        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("Debes ingresar la nueva contraseña.");
        }
        if (confirmPassword == null || !newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Las contraseñas ingresadas no coinciden.");
        }
        validatePasswordPolicy(newPassword);

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        String prev = resetToken.getStatus().name();
        resetToken.markUsed();
        if (movementService != null) {
            movementService.record(
                    MovementEntityType.PASSWORD_RESET,
                    resetToken.getId(),
                    "Recuperación @" + user.getUsername(),
                    prev,
                    resetToken.getStatus().name(),
                    user,
                    "Contraseña restablecida exitosamente mediante enlace de correo"
            );
        }
        return user;
    }

    private void validatePasswordPolicy(String newPassword) {
        boolean hasUppercase = newPassword.chars().anyMatch(Character::isUpperCase);
        boolean hasDigit = newPassword.chars().anyMatch(Character::isDigit);
        if (newPassword.length() < 8 || newPassword.length() > 72 || !hasUppercase || !hasDigit) {
            throw new IllegalArgumentException("La contraseña debe tener de 8 a 72 caracteres, una mayúscula y un número.");
        }
    }
}
