package in.fyndo.auth;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserProfileResponse user) { }
