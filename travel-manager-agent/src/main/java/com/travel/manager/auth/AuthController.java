package com.travel.manager.auth;

import com.travel.manager.auth.AuthModels.LoginRequest;
import com.travel.manager.auth.AuthModels.RegisterRequest;
import com.travel.manager.auth.AuthModels.UserResponse;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final TokenService tokenService;
    private final boolean cookieSecure;

    public AuthController(AuthService authService, TokenService tokenService,
                          @Value("${travel.auth.cookie-secure:false}") boolean cookieSecure) {
        this.authService = authService;
        this.tokenService = tokenService;
        this.cookieSecure = cookieSecure;
    }

    @PostMapping("/register")
    public UserResponse register(@Valid @RequestBody RegisterRequest request, HttpServletResponse response) {
        TravelUserEntity user = authService.register(request);
        setCookie(response, tokenService.create(user.getId()), tokenService.validity().getSeconds());
        return authService.response(user);
    }

    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        TravelUserEntity user = authService.login(request);
        setCookie(response, tokenService.create(user.getId()), tokenService.validity().getSeconds());
        return authService.response(user);
    }

    @GetMapping("/me")
    public UserResponse me() {
        return authService.response(authService.requireById(CurrentUser.id()));
    }

    @PostMapping("/logout")
    public void logout(HttpServletResponse response) {
        setCookie(response, "", 0);
    }

    private void setCookie(HttpServletResponse response, String value, long maxAge) {
        ResponseCookie cookie = ResponseCookie.from(TokenAuthenticationFilter.COOKIE_NAME, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
