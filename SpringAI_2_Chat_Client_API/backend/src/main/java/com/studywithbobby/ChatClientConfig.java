package com.studywithbobby;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
                .build();
    }
}
