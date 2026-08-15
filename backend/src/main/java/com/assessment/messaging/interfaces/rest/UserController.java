package com.assessment.messaging.interfaces.rest;

import com.assessment.messaging.infrastructure.connection.WebSocketConnectionManager;
import com.assessment.messaging.infrastructure.security.JwtService;
import com.assessment.messaging.user.User;
import com.assessment.messaging.user.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class UserController {

    private final UserRepository userRepository;
    private final WebSocketConnectionManager connectionManager;
    private final JwtService jwtService;

    public UserController(UserRepository userRepository, WebSocketConnectionManager connectionManager, JwtService jwtService) {
        this.userRepository = userRepository;
        this.connectionManager = connectionManager;
        this.jwtService = jwtService;
    }

    // blank search lists everyone; caller's own id is filtered out since self-chat is out of scope
    @GetMapping("/users")
    public List<UserResponse> search(@RequestHeader("Authorization") String authorization,
                                      @RequestParam(required = false, defaultValue = "") String search) {
        Long callerId = jwtService.validateAndExtractUserId(authorization.replace("Bearer ", ""));

        List<User> users = search.isBlank()
                ? userRepository.findAll()
                : userRepository.findByUsernameContainingIgnoreCase(search);

        return users.stream()
                .filter(user -> !user.getId().equals(callerId))
                .map(user -> new UserResponse(user.getId(), user.getUsername(), connectionManager.isOnline(user.getId())))
                .toList();
    }

    private record UserResponse(Long id, String username, boolean online) {
    }
}
