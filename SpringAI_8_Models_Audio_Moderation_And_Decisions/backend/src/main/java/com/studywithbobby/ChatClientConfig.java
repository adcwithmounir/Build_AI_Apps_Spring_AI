package com.studywithbobby;

import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SafeGuardAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

@Configuration
public class ChatClientConfig {

    @Bean
    public ChatClient tutorChatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem("""
                        You are Bobby, a kind tutor for students aged 13 to 15.
                        Answer only with the help of the course below.
                        Explain step by step, with short sentences, and check the answer at the end.
                        Answer in plain text, without Markdown, in under 150 words.

                        Course:
                        {course}
                        """)
                .defaultAdvisors(
                        SafeGuardAdvisor.builder()
                                .sensitiveWords(List.of("my address", "phone number", "password"))
                                .failureResponse("Please keep your personal details private. Let's get back to maths!")
                                .order(Ordered.HIGHEST_PRECEDENCE)
                                .build(),
                        new GuideAdvisor(),
                        new SimpleLoggerAdvisor(
                                request -> "Question: " + request.prompt().getUserMessage().getText()
                                        + " | guide: " + request.context().getOrDefault(GuideAdvisor.GUIDE, false),
                                response -> "Tokens: " + response.getMetadata().getUsage().getTotalTokens(),
                                Ordered.LOWEST_PRECEDENCE - 1))
                .build();
    }
}
