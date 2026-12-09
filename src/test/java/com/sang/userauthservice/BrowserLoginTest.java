package com.sang.userauthservice;

import com.sang.userauthservice.controller.BrowserLoginController;
import com.sang.userauthservice.model.User;
import com.sang.userauthservice.security.SocialLoginSuccessHandler;
import com.sang.userauthservice.service.JwtService;
import com.sang.userauthservice.service.SocialLoginService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BrowserLoginTest {
    @ParameterizedTest
    @ValueSource(strings = {"google", "github"})
    void deliversProviderSessionOnce(String provider) throws Exception {
        var controller = new BrowserLoginController("http://localhost:8081");
        var request = new MockHttpServletRequest();
        var start = controller.start(provider, request.getSession());
        assertEquals("/oauth2/authorization/" + provider, start.getHeaders().getLocation().getPath());

        var jwt = mock(JwtService.class);
        var accounts = mock(SocialLoginService.class);
        var user = new User();
        when(accounts.findOrCreate(provider, "subject")).thenReturn(user);
        when(jwt.generateToken(user)).thenReturn("test-session");
        var login = mock(OAuth2AuthenticationToken.class);
        var principal = mock(OAuth2User.class);
        when(login.getPrincipal()).thenReturn(principal);
        when(login.getName()).thenReturn("subject");
        when(login.getAuthorizedClientRegistrationId()).thenReturn(provider);
        when(principal.getAttribute("name")).thenReturn("Shopper");
        var response = new MockHttpServletResponse();
        new SocialLoginSuccessHandler(jwt, accounts, "http://localhost:4200")
                .onAuthenticationSuccess(request, response, login);

        assertEquals("http://localhost:4200/signin/complete", response.getRedirectedUrl());
        assertEquals(401, controller.exchange(new MockHttpServletRequest()).getStatusCode().value());
        var body = controller.exchange(request).getBody();
        assertNotNull(body);
        assertEquals("test-session", body.getToken());
        assertEquals("Shopper", body.getDisplayName());
        assertEquals(401, controller.exchange(request).getStatusCode().value());
    }
}
