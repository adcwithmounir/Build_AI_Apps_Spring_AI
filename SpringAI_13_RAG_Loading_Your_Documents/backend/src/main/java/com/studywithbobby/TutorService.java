package com.studywithbobby;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.ai.model.tool.ToolCallDecision;
import org.springframework.ai.model.tool.ToolCallDecisions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.session.EventFilter;
import org.springframework.ai.session.SessionEvent;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.support.ToolCallbacks;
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
    private final HomeworkActions homeworkActions;
    private final ToolCallingManager toolCallingManager;
    private final Map<String, ChatResponse> paused = new ConcurrentHashMap<>();

    public TutorService(ChatClient chatClient, CourseService courseService, MessageCheck messageCheck,
                        SessionService sessionService, HomeworkActions homeworkActions,
                        ToolCallingManager toolCallingManager) {
        this.chatClient = chatClient;
        this.courseService = courseService;
        this.messageCheck = messageCheck;
        this.sessionService = sessionService;
        this.homeworkActions = homeworkActions;
        this.toolCallingManager = toolCallingManager;
    }

    private static String sessionId(String student, Long courseId) {
        return student + ":course-" + courseId;
    }

    public Reply ask(Long courseId, String question, boolean guide, String student) {
        String id = sessionId(student, courseId);
        Optional<String> refusal = messageCheck.refusal(question, sessionService.getActiveMessages(id));
        if (refusal.isPresent()) {
            return new Reply(refusal.get(), List.of());
        }
        Course course = courseService.findById(courseId);

        ChatResponse response = chatClient.prompt()
                .system(s -> s.param("course", course.text()))
                .user(question)
                .advisors(a -> a.param(GuideAdvisor.GUIDE, guide))
                .advisors(SessionAdvisors.session(id))
                .tools(homeworkActions)
                .toolContext(Map.of("student", student))
                .call()
                .chatResponse();

        log.info("Tokens: {} | finish: {}",
                response.getMetadata().getUsage().getTotalTokens(),
                response.getResult().getMetadata().getFinishReasonCategory());

        AssistantMessage output = response.getResult().getOutput();
        if (ToolCallDecisions.isAwaitingDecision(response)) {
            paused.put(id, response);
            List<String> waiting = output.getToolCalls().stream()
                    .map(call -> call.name() + " " + call.arguments())
                    .toList();
            return new Reply(output.getText(), waiting);
        }
        return new Reply(output.getText(), List.of());
    }

    public Reply decide(Long courseId, String student, boolean allow) {
        String id = sessionId(student, courseId);
        ChatResponse reply = paused.remove(id);
        AssistantMessage message = reply.getResult().getOutput();
        String notYet = "The student does not want to hand it in yet.";
        ToolCallDecisions decisions = new ToolCallDecisions(ToolCallDecisions.toolCallKeys(message).stream()
                .map(key -> allow ? ToolCallDecision.allow(key) : ToolCallDecision.deny(key, notYet))
                .toList());

        ToolCallingChatOptions options = ToolCallingChatOptions.builder()
                .toolCallbacks(ToolCallbacks.from(homeworkActions))
                .toolContext(Map.of("student", student))
                .build();
        ToolExecutionResult result = toolCallingManager.executeToolCalls(new Prompt(List.of(), options), reply, decisions);
        List<Message> history = result.conversationHistory();

        Course course = courseService.findById(courseId);
        String answer = chatClient.prompt()
                .system(s -> s.param("course", course.text()))
                .messages(history.getLast())
                .advisors(SessionAdvisors.session(id))
                .tools(homeworkActions)
                .toolContext(Map.of("student", student))
                .call()
                .content();
        return new Reply(answer, List.of());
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
                .toolContext(Map.of("student", student))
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
                .filter(event -> event.getMessageType() != MessageType.TOOL)
                .map(this::line)
                .toList();
        int logged = sessionService.getEvents(id, EventFilter.all()).size();
        return new History(lines, view.size(), logged);
    }

    private ChatLine line(SessionEvent event) {
        if (event.getMessage() instanceof AssistantMessage message && message.hasToolCalls()) {
            String calls = message.getToolCalls().stream()
                    .map(call -> call.name() + " " + call.arguments())
                    .collect(Collectors.joining(", "));
            return new ChatLine("tool", "Bobby called " + calls);
        }
        String from = event.isSynthetic() ? "summary" : event.getMessageType() == MessageType.USER ? "student" : "bobby";
        return new ChatLine(from, event.getMessage().getText());
    }

    public void forget(Long courseId, String student) {
        sessionService.delete(sessionId(student, courseId));
        log.info("Conversation deleted: {}", sessionId(student, courseId));
    }
}
