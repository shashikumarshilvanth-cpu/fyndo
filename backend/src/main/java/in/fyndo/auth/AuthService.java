package in.fyndo.auth;

import in.fyndo.api.ApiException;
import in.fyndo.security.CurrentUser;
import in.fyndo.security.JwtService;
import in.fyndo.user.AppUser;
import in.fyndo.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CurrentUser currentUser;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService, CurrentUser currentUser) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.currentUser = currentUser;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) throw ApiException.conflict("An account already exists for this email.");
        AppUser user = users.save(new AppUser(request.name().trim(), email, passwordEncoder.encode(request.password())));
        return response(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        } catch (org.springframework.security.core.AuthenticationException exception) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
        AppUser user = users.findByEmailIgnoreCase(email).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect."));
        return response(user);
    }

    @Transactional(readOnly = true)
    public UserProfileResponse profile() { return UserProfileResponse.from(currentUser.require()); }

    @Transactional
    public UserProfileResponse updateProfile(UpdateProfileRequest request) {
        AppUser user = currentUser.require();
        String email = request.email().trim().toLowerCase();
        users.findByEmailIgnoreCase(email).filter(existing -> !existing.getId().equals(user.getId()))
                .ifPresent(existing -> { throw ApiException.conflict("That email is already in use."); });
        user.setFullName(request.name().trim());
        user.setEmail(email);
        user.setPhone(request.phone() == null || request.phone().isBlank() ? null : request.phone().trim());
        return UserProfileResponse.from(users.save(user));
    }

    private AuthResponse response(AppUser user) {
        return new AuthResponse(jwtService.createAccessToken(user), "Bearer", jwtService.expirationSeconds(), UserProfileResponse.from(user));
    }
}
