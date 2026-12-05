package com.studywithbobby;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class TutorService {

    private static final Logger log = LoggerFactory.getLogger(TutorService.class);

    private final ChatClient chatClient;
    private final CourseService courseService;

    public TutorService(ChatClient chatClient, CourseService courseService) {
        this.chatClient = chatClient;
        this.courseService = courseService;
    }

    public String ask(Long courseId, String question, boolean guide) {
        Course course = courseService.findById(courseId);

        ChatResponse response = chatClient.prompt()
                .system(s -> s.param("course", course.text()))
                .user(question)
                .advisors(a -> a.param(GuideAdvisor.GUIDE, guide))
                .call()
                .chatResponse();

        log.info("Tokens: {} | finish: {}",
                response.getMetadata().getUsage().getTotalTokens(),
                response.getResult().getMetadata().getFinishReasonCategory());

        return response.getResult().getOutput().getText();
    }

    public Flux<String> askStream(Long courseId, String question, boolean guide) {
        Course course = courseService.findById(courseId);

        return chatClient.prompt()
                .system(s -> s.param("course", course.text()))
                .user(question)
                .advisors(a -> a.param(GuideAdvisor.GUIDE, guide))
                .stream()
                .content();
    }
}
