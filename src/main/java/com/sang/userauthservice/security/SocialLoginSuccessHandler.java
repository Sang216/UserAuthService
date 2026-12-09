package com.sang.userauthservice.security;

import com.sang.userauthservice.model.User;
import com.sang.userauthservice.service.JwtService;
import com.sang.userauthservice.service.SocialLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.sang.userauthservice.controller.BrowserLoginController;
import org.springframework.beans.factory.annotation.Value;
import jakarta.servlet.http.HttpSession;
import com.sang.userauthservice.dto.LoginResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class SocialLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final JwtService jwtService;
    private final SocialLoginService socialLoginService;

    private final String storefrontOrigin;

    public SocialLoginSuccessHandler(JwtService jwtService, SocialLoginService socialLoginService,
            @Value("${shopnest.storefront.origin:http://localhost:4200}") String storefrontOrigin) {
        this.jwtService = jwtService;
        this.socialLoginService = socialLoginService;
        this.storefrontOrigin = storefrontOrigin;
    }

    @Override
    public void onAuthenticationSuccess(@NonNull HttpServletRequest request,
                                        HttpServletResponse response,
                                        @NonNull Authentication authentication) throws IOException {

        OAuth2AuthenticationToken login = (OAuth2AuthenticationToken) authentication;
        // "github" or "google", the name we gave the login in application.properties.
        String provider = login.getAuthorizedClientRegistrationId();
        // The person's id at that provider: GitHub's id, or Google's sub.
        String providerUserId = login.getName();

        User user = socialLoginService.findOrCreate(provider, providerUserId);

        String token = jwtService.generateToken(user);
        response.setHeader("Cache-Control", "no-store");
        HttpSession session = request.getSession(false);
        if (session != null && provider.equals(session.getAttribute(BrowserLoginController.PROVIDER))) {
            session.removeAttribute(BrowserLoginController.PROVIDER);
            String name = login.getPrincipal().getAttribute("name");
            if (name == null || name.isBlank()) name = login.getPrincipal().getAttribute("login");
            LoginResponse result = new LoginResponse();
            result.setToken(token);
            result.setDisplayName(name == null || name.isBlank() ? provider : name);
            session.setAttribute(BrowserLoginController.TOKEN, result);
            session.setMaxInactiveInterval(90);
            response.sendRedirect(storefrontOrigin + "/signin/complete");
            return;
        }
        response.setContentType("application/json");
        response.getWriter().write("{\"token\":\"" + token + "\"}");
    }
}
