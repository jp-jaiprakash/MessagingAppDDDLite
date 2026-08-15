package com.assessment.messaging.interfaces.rest;

import com.assessment.messaging.domain.ConversationRepository;
import com.assessment.messaging.domain.Message;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// GET /messages -- also doubles as initial history load, not just reconnect
// catch-up (DESIGN.md 1) -- same query serves both, sinceSequenceNo just defaults to 0
@RestController
public class MessageHistoryController {

    private final ConversationRepository conversationRepository;

    public MessageHistoryController(ConversationRepository conversationRepository) {
        this.conversationRepository = conversationRepository;
    }

    @GetMapping("/messages")
    public List<Message> getMessages(@RequestParam Long conversationId,
                                      @RequestParam(defaultValue = "0") Long since) {
        return conversationRepository.findMessagesSince(conversationId, since);
    }
}
