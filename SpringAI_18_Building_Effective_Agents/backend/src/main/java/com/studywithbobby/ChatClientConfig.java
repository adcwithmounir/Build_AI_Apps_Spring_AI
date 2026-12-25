package com.studywithbobby;

import java.util.List;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SafeGuardAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.ChatModelSummarizer;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

@Configuration
public class ChatClientConfig {

    @Bean
    public ChatClient tutorChatClient(ChatClient.Builder builder, SessionService sessionService, ChatModel chatModel,
                                       SchoolTools schoolTools,
                                       SyncMcpToolCallbackProvider mcpTools) {
        List<Advisor> memory = SessionAdvisors.builder(sessionService)
                .compaction(new TurnCountTrigger(4),
                        WindowCompactionStrategy.builder()
                                .lastTurns(2)
                                .summarizer(ChatModelSummarizer.builder(chatModel).build())
                                .build())
                .build();

        return builder
                .defaultSystem("""
                        You are Bobby, a kind tutor for students aged 13 to 15.
                        Answer only with the help of the course below.
                        Explain step by step, with short sentences, and check the answer at the end.
                        Answer in plain text, without Markdown, in under 150 words.
                        For homework, grades and checking a solution, use your tools: never guess.
                        For test dates, the calendar and the timetable, read the school files.

                        Course:
                        {course}
                        """)
                .defaultOptions(AnthropicChatOptions.builder().thinkingDisabled())
                .defaultTools(schoolTools, mcpTools)
                .defaultAdvisors(memory)
                .defaultAdvisors(
                        SafeGuardAdvisor.builder()
                                .sensitiveWords(List.of("my address", "phone number", "password"))
                                .failureResponse("Please keep your personal details private. Let's get back to maths!")
                                .order(Ordered.HIGHEST_PRECEDENCE)
                                .build(),
                        new GuideAdvisor(),
                        new SimpleLoggerAdvisor(
                                request -> "Question: " + request.prompt().getUserMessage().getText()
                                        + " | messages sent: " + request.prompt().getInstructions().size(),
                                response -> "Tokens: " + response.getMetadata().getUsage().getTotalTokens(),
                                Ordered.LOWEST_PRECEDENCE - 1))
                .build();
    }
}
