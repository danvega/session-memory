package dev.danvega.memory;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatController {

    private final ChatClient chatClient;

    public ChatController(ChatClient.Builder builder, SessionService sessionService) {
        this.chatClient = builder
                // Set up once. build() returns a List<Advisor> with TWO advisors:
                //   SessionTurnAdvisor:   runs once per prompt().call(), handles compaction
                //   SessionMemoryAdvisor: runs on every model call, loads the history
                //                         into the prompt and appends new messages as events
                // They know HOW to load and save history, but not WHOSE history.
                .defaultAdvisors(SessionAdvisors.builder(sessionService).build())
                .build();
    }

    @PostMapping("/chat/{sessionId}")
    public String chat(@PathVariable String sessionId, @RequestBody String message) {
        return chatClient.prompt()
                .user(message)
                // Per request. This adds no advisor. It only passes the session id
                // to the advisors above, so they use this conversation's log.
                // Leave it out and the call throws: there is no default session.
                .advisors(SessionAdvisors.session(sessionId))
                .call()
                .content();
    }
}
