package dev.incidentflow.api.service;

import dev.incidentflow.api.dto.LoginRequest;
import dev.incidentflow.api.dto.LoginResponse;
import dev.incidentflow.api.dto.UserResponse;
import dev.incidentflow.api.entity.UserAccount;
import dev.incidentflow.api.exception.InvalidCredentialsException;
import dev.incidentflow.api.repository.UserAccountRepository;
import dev.incidentflow.api.security.AccountPrincipal;
import dev.incidentflow.api.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inicio de sesión y consulta del usuario autenticado.
 */
@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserAccountRepository userAccountRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Valida las credenciales y emite un JWT.
     *
     * @param request correo y contraseña
     * @return token y datos del usuario
     * @throws InvalidCredentialsException si la cuenta no existe, está inactiva o la contraseña no coincide
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(InvalidCredentialsException::new);
        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        AccountPrincipal principal = new AccountPrincipal(user);
        return new LoginResponse(jwtService.createToken(principal), "Bearer", toUserResponse(user));
    }

    /**
     * Devuelve el usuario autenticado.
     *
     * @param principal usuario de la sesión
     * @return datos públicos de la cuenta
     */
    @Transactional(readOnly = true)
    public UserResponse currentUser(AccountPrincipal principal) {
        UserAccount user = userAccountRepository.findById(principal.getId())
                .orElseThrow(InvalidCredentialsException::new);
        return toUserResponse(user);
    }

    private UserResponse toUserResponse(UserAccount user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole());
    }
}
