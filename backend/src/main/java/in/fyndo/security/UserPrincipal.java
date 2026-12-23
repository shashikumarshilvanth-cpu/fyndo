package in.fyndo.security;

import in.fyndo.user.AppUser;
import in.fyndo.user.UserRole;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public final class UserPrincipal implements UserDetails {
    private final AppUser user;

    public UserPrincipal(AppUser user) { this.user = user; }
    public UUID id() { return user.getId(); }
    public AppUser user() { return user; }
    public UserRole role() { return user.getRole(); }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())); }
    @Override public String getPassword() { return user.getPasswordHash(); }
    @Override public String getUsername() { return user.getEmail(); }
    @Override public boolean isEnabled() { return user.isEnabled(); }
}
