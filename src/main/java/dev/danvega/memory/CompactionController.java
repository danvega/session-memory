package dev.danvega.memory;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CompactionController {

    /*
        Compaction maps onto something you know. MessageWindowChatMemory(maxMessages) did two jobs in one setting.
        It decided when to trim and what to keep, and then it deleted the rest. Session splits those two jobs and deletes
        nothing:

        Trigger: when to compact. new TurnCountTrigger(20) fires once the view holds more than 20 turns.
        There's also a TokenCountTrigger for compacting by size.

        Strategy: what the model keeps seeing. WindowCompactionStrategy.builder().lastTurns(10).build() keeps the last 10
        turns. You can add .summarizer(...) so the older turns become a short summary instead of disappearing from the view.

        The result: a new COMPACTION event is appended to the log. The view starts after it. The old rows stay in the table.
     */

    private final ChatClient chatClient;

    public CompactionController(ChatClient.Builder builder, SessionService sessionService) {
        this.chatClient = builder
                .defaultAdvisors(SessionAdvisors
                        .builder(sessionService)
                        .compaction(new TurnCountTrigger(3), WindowCompactionStrategy.builder().lastTurns(3).build())
                        .build()
                )
                .build();
    }

    @PostMapping("/compact/{sessionId}")
    public String chat(@PathVariable String sessionId, @RequestBody String message) {
        return chatClient.prompt()
                .user(message)
                .advisors(SessionAdvisors.session(sessionId))
                .call()
                .content();
    }
}
