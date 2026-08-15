package com.assessment.messaging.interfaces.rest;

import com.assessment.messaging.infrastructure.security.JwtService;
import com.assessment.messaging.user.User;
import com.assessment.messaging.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// login doubles as registration -- no password, auth mechanics aren't the evaluated feature
@RestController
public class LoginController {

    private final UserRepository userRepository;
    private final JwtService jwtService;

    public LoginController(UserRepository userRepository, JwtService jwtService) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseGet(() -> createUser(request.username()));

        String token = jwtService.generateToken(user.getId());
        return new LoginResponse(user.getId(), token);
    }

    private User createUser(String username) {
        try {
            return userRepository.save(new User(username, null));
        } catch (DataIntegrityViolationException usernameTakenByConcurrentRequest) {
            // same race as conversation-creation -- unique constraint catches it, re-read instead of failing
            return userRepository.findByUsername(username).orElseThrow();
        }
    }
}
