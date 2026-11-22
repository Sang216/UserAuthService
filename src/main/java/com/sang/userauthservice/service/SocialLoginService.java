package com.sang.userauthservice.service;

import com.sang.userauthservice.model.Role;
import com.sang.userauthservice.model.User;
import com.sang.userauthservice.respository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SocialLoginService {

    private final UserRepository userRepository;

    // Find the person by provider and the provider's id. Never by email.
    // A new person always starts as USER. A provider cannot make anyone an ADMIN.
    public User findOrCreate(String provider, String providerUserId) {
        return userRepository.findByProviderAndProviderUserId(provider, providerUserId)
                .orElseGet(() -> {
                    User user = new User();
                    user.setProvider(provider);
                    user.setProviderUserId(providerUserId);
                    user.setRole(Role.USER);
                    return userRepository.save(user);
                });
    }
}
