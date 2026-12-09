package com.sang.userauthservice.controller;

import com.sang.userauthservice.dto.LoginResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController
@RequestMapping("/auth/browser")
public class BrowserLoginController {
    public static final String PROVIDER = "browserLoginProvider";
    public static final String TOKEN = "browserLoginToken";
    private final String publicOrigin;

    public BrowserLoginController(@Value("${shopnest.auth.public-origin:http://localhost:8081}") String publicOrigin) {
        this.publicOrigin = publicOrigin;
    }

    @GetMapping("/start/{provider}")
    public ResponseEntity<Void> start(@PathVariable String provider, HttpSession session) {
        if (!provider.equals("google") && !provider.equals("github")) return ResponseEntity.notFound().build();
        session.removeAttribute(TOKEN);
        session.setAttribute(PROVIDER, provider);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(publicOrigin + "/oauth2/authorization/" + provider)).build();
    }

    @PostMapping(value = "/exchange", headers = "X-ShopNest-Login=1")
    public ResponseEntity<LoginResponse> exchange(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        synchronized (session) {
            LoginResponse body = (LoginResponse) session.getAttribute(TOKEN);
            if (body == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            session.removeAttribute(TOKEN);
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
        }
    }
}
