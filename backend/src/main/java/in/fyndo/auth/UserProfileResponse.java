package in.fyndo.auth;

import in.fyndo.user.AppUser;
import in.fyndo.user.UserRole;
import java.util.UUID;

public record UserProfileResponse(UUID id, String name, String email, String phone, UserRole role, String city) {
    public static UserProfileResponse from(AppUser user) {
        return new UserProfileResponse(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(), user.getRole(), "Bidar, Karnataka");
    }
}
