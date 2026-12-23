package in.fyndo.config;

import in.fyndo.user.AppUser;
import in.fyndo.user.UserRepository;
import in.fyndo.user.UserRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminSeeder implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String email;
    private final String password;
    private final String name;

    public AdminSeeder(UserRepository users, PasswordEncoder encoder,
                       @Value("${ADMIN_EMAIL:}") String email,
                       @Value("${ADMIN_PASSWORD:}") String password,
                       @Value("${ADMIN_NAME:Fyndo Admin}") String name) {
        this.users = users; this.encoder = encoder; this.email = email; this.password = password; this.name = name;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank() || users.existsByEmailIgnoreCase(email)) return;
        if (password.length() < 12) throw new IllegalStateException("ADMIN_PASSWORD must be at least 12 characters.");
        AppUser admin = new AppUser(name, email, encoder.encode(password));
        admin.setRole(UserRole.ADMIN);
        users.save(admin);
    }
}
