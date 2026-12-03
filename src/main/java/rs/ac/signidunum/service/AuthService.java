package rs.ac.signidunum.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.ac.signidunum.dto.AuthResponse;
import rs.ac.signidunum.dto.LoginRequest;
import rs.ac.signidunum.dto.RegisterRequest;
import rs.ac.signidunum.entity.Role;
import rs.ac.signidunum.entity.User;
import rs.ac.signidunum.exception.ConflictException;
import rs.ac.signidunum.exception.UnauthorizedException;
import rs.ac.signidunum.repo.UserRepository;
import rs.ac.signidunum.security.JwtService;
import rs.ac.signidunum.util.TextUtils;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = TextUtils.normalizeEmail(request.getEmail());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("Nalog sa ovom email adresom već postoji");
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(TextUtils.normalizePhone(request.getPhone()));
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.USER);

        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved);
        return toAuthResponse(token, saved);
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = TextUtils.normalizeEmail(request.getEmail());
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Pogrešan email ili lozinka"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new UnauthorizedException("Pogrešan email ili lozinka");
        }

        String token = jwtService.generateToken(user);
        return toAuthResponse(token, user);
    }

    public AuthResponse toAuthResponse(String token, User user) {
        return new AuthResponse(
                token,
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole()
        );
    }
}
