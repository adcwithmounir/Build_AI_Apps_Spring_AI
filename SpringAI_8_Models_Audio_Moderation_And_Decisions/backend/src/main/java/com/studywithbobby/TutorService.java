package com.studywithbobby;

import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.content.Media;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;

@Service
public class TutorService {

    private static final Logger log = LoggerFactory.getLogger(TutorService.class);

    private static final List<MimeType> SUPPORTED = List.of(
            Media.Format.IMAGE_PNG, Media.Format.IMAGE_JPEG, Media.Format.IMAGE_GIF,
            Media.Format.IMAGE_WEBP, Media.Format.DOC_PDF);

    private static final String PHOTO_PROMPT = """
            The student sends their work as a file.
            First read it line by line, and check each line against the line before it.
            Then answer the student's question: {question}
            """;

    private final ChatClient chatClient;
    private final CourseService courseService;
    private final MessageCheck messageCheck;

    public TutorService(ChatClient chatClient, CourseService courseService, MessageCheck messageCheck) {
        this.chatClient = chatClient;
        this.courseService = courseService;
        this.messageCheck = messageCheck;
    }

    public String ask(Long courseId, String question, boolean guide) {
        Optional<String> refusal = messageCheck.refusal(question);
        if (refusal.isPresent()) {
            return refusal.get();
        }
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
        Optional<String> refusal = messageCheck.refusal(question);
        if (refusal.isPresent()) {
            return Flux.just(refusal.get());
        }
        Course course = courseService.findById(courseId);

        return chatClient.prompt()
                .system(s -> s.param("course", course.text()))
                .user(question)
                .advisors(a -> a.param(GuideAdvisor.GUIDE, guide))
                .stream()
                .content();
    }

    public String askAboutPhoto(Long courseId, String question, boolean guide, MultipartFile photo) {
        Course course = courseService.findById(courseId);
        MimeType mimeType = MimeType.valueOf(photo.getContentType());
        if (!SUPPORTED.contains(mimeType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send a photo (PNG, JPEG, GIF, WebP) or a PDF.");
        }

        ChatResponse response = chatClient.prompt()
                .system(s -> s.param("course", course.text()))
                .user(u -> u.text(PHOTO_PROMPT).param("question", question)
                        .media(mimeType, photo.getResource()))
                .advisors(a -> a.param(GuideAdvisor.GUIDE, guide))
                .call()
                .chatResponse();

        log.info("Photo: {}, {} KB | prompt tokens: {}",
                mimeType, photo.getSize() / 1024,
                response.getMetadata().getUsage().getPromptTokens());

        return response.getResult().getOutput().getText();
    }
}
