package com.assessment.messaging.infrastructure.config;

import io.jsonwebtoken.JwtException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// without this, an expired/invalid token on a REST call (UserController,
// ConversationController) surfaces as a raw 500 -- the frontend can't tell "your
// session expired" apart from "something actually broke". Doesn't touch WebSocket
// auth at all -- HandShakeAuthInterceptor already rejects invalid tokens at handshake
// time on its own.
@RestControllerAdvice
public class JwtExceptionHandler {

    @ExceptionHandler(JwtException.class)
    public ResponseEntity<Void> handleInvalidToken() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
}
