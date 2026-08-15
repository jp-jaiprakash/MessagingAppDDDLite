package com.assessment.messaging.interfaces.rest;

import com.assessment.messaging.domain.Conversation;
import com.assessment.messaging.domain.ConversationRepository;
import com.assessment.messaging.infrastructure.security.JwtService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ConversationController {

    private final ConversationRepository conversationRepository;
    private final JwtService jwtService;

    public ConversationController(ConversationRepository conversationRepository, JwtService jwtService) {
        this.conversationRepository = conversationRepository;
        this.jwtService = jwtService;
    }

    @PostMapping("/conversations")
    public ConversationResponse start(@RequestHeader("Authorization") String authorization,
                                       @RequestParam Long otherUserId) {
        Long callerId = jwtService.validateAndExtractUserId(authorization.replace("Bearer ", ""));
        Conversation conversation = conversationRepository.findOrCreateConversation(callerId, otherUserId);
        return new ConversationResponse(conversation.getId(), conversation.getUserAId(), conversation.getUserBId());
    }
}
