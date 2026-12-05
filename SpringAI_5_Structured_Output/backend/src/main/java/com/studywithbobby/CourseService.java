package com.studywithbobby;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ResponseEntity;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.RateLimit;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
public class CourseService {

    private static final Logger log = LoggerFactory.getLogger(CourseService.class);

    private final List<Course> courses = new ArrayList<>();
    private final ChatClient chatClient;
    private final Resource systemTemplate;
    private final Resource userTemplate;
    private final Resource quizSystem;
    private final Resource quizUser;

    public CourseService(ChatClient.Builder builder,
            @Value("classpath:/prompts/explain-system.st") Resource systemTemplate,
            @Value("classpath:/prompts/explain-user.st") Resource userTemplate,
            @Value("classpath:/prompts/quiz-system.st") Resource quizSystem,
            @Value("classpath:/prompts/quiz-user.st") Resource quizUser) {
        this.chatClient = builder.build();
        this.systemTemplate = systemTemplate;
        this.userTemplate = userTemplate;
        this.quizSystem = quizSystem;
        this.quizUser = quizUser;
    }

    public Course add(String title, String text) {
        Course course = new Course((long) courses.size() + 1, title, text);
        courses.add(course);
        return course;
    }

    public List<Course> findAll() {
        return courses;
    }

    public Course findById(Long id) {
        return courses.stream()
                .filter(c -> c.id().equals(id))
                .findFirst()
                .orElseThrow(NoSuchElementException::new);
    }

    public Explanation explain(Long id, Level level) {
        Course course = findById(id);

        Message system = new SystemPromptTemplate(systemTemplate)
                .createMessage(Map.of("level", level.label(), "rules", level.rules()));
        Message user = new PromptTemplate(userTemplate)
                .createMessage(Map.of("title", course.title(), "course", course.text()));

        ChatOptions options = ChatOptions.builder()
                .maxTokens(2000)
                .build();

        ChatResponse response = chatClient.prompt(new Prompt(List.of(system, user), options))
                .call()
                .chatResponse();

        ChatResponseMetadata metadata = response.getMetadata();
        Usage usage = metadata.getUsage();
        RateLimit rateLimit = metadata.getRateLimit();
        log.info("Requests: {} left of {}", rateLimit.getRequestsRemaining(), rateLimit.getRequestsLimit());

        return new Explanation(response.getResult().getOutput().getText(), metadata.getModel(),
                usage.getPromptTokens(), usage.getCompletionTokens(), usage.getTotalTokens());
    }

    public Quiz quiz(Long id, int count) {
        Course course = findById(id);

        ResponseEntity<ChatResponse, Quiz> result = chatClient.prompt()
                .system(quizSystem)
                .user(u -> u.text(quizUser)
                        .param("count", count)
                        .param("title", course.title())
                        .param("course", course.text()))
                .options(ChatOptions.builder().maxTokens(4000))
                .call()
                .responseEntity(Quiz.class, spec -> spec
                        .useProviderStructuredOutput()
                        .validateSchema());

        Usage usage = result.response().getMetadata().getUsage();
        log.info("Quiz: {} questions, {} tokens", result.entity().questions().size(), usage.getTotalTokens());

        return result.entity();
    }
}
