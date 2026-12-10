package com.studywithbobby;

import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.content.Media;
import org.springframework.ai.session.EventFilter;
import org.springframework.ai.session.SessionEvent;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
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
    private final SessionService sessionService;

    public TutorService(ChatClient chatClient, CourseService courseService, MessageCheck messageCheck,
                        SessionService sessionService) {
        this.chatClient = chatClient;
        this.courseService = courseService;
        this.messageCheck = messageCheck;
        this.sessionService = sessionService;
    }

    private static String sessionId(String student, Long courseId) {
        return student + ":course-" + courseId;
    }

    public String ask(Long courseId, String question, boolean guide, String student) {
        String id = sessionId(student, courseId);
        Optional<String> refusal = messageCheck.refusal(question, sessionService.getActiveMessages(id));
        if (refusal.isPresent()) {
            return refusal.get();
        }
        Course course = courseService.findById(courseId);

        ChatResponse response = chatClient.prompt()
                .system(s -> s.param("course", course.text()))
                .user(question)
                .advisors(a -> a.param(GuideAdvisor.GUIDE, guide))
                .advisors(SessionAdvisors.session(id))
                .call()
                .chatResponse();

        log.info("Tokens: {} | finish: {}",
                response.getMetadata().getUsage().getTotalTokens(),
                response.getResult().getMetadata().getFinishReasonCategory());

        return response.getResult().getOutput().getText();
    }

    public Flux<String> askStream(Long courseId, String question, boolean guide, String student) {
        String id = sessionId(student, courseId);
        Optional<String> refusal = messageCheck.refusal(question, sessionService.getActiveMessages(id));
        if (refusal.isPresent()) {
            return Flux.just(refusal.get());
        }
        Course course = courseService.findById(courseId);

        return chatClient.prompt()
                .system(s -> s.param("course", course.text()))
                .user(question)
                .advisors(a -> a.param(GuideAdvisor.GUIDE, guide))
                .advisors(SessionAdvisors.session(id))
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

    public History history(Long courseId, String student) {
        String id = sessionId(student, courseId);
        if (sessionService.findById(id) == null) {
            return new History(List.of(), 0, 0);
        }
        List<SessionEvent> view = sessionService.getEvents(id, EventFilter.active());
        List<ChatLine> lines = view.stream()
                .filter(event -> !(event.isSynthetic() && event.getMessageType() == MessageType.USER))
                .map(event -> new ChatLine(
                        event.isSynthetic() ? "summary" : event.getMessageType() == MessageType.USER ? "student" : "bobby",
                        event.getMessage().getText()))
                .toList();
        int logged = sessionService.getEvents(id, EventFilter.all()).size();
        return new History(lines, view.size(), logged);
    }

    public void forget(Long courseId, String student) {
        sessionService.delete(sessionId(student, courseId));
        log.info("Conversation deleted: {}", sessionId(student, courseId));
    }
}
