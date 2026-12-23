package com.studywithbobby;

import com.anthropic.models.messages.OutputConfig.Effort;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.stereotype.Component;

@Component
public class JudgeAdvisor implements CallAdvisor {

    public static final String RATING = "rating";

    private static final Logger log = LoggerFactory.getLogger(JudgeAdvisor.class);

    private static final PromptTemplate JUDGE_PROMPT = new PromptTemplate("""
            A tutor answers a student aged 13 to 15, with the help of a course.
            Rate the answer with a whole number from 1 to 4:
            1: wrong, or beside the question
            2: an important step is missing
            3: correct, but the result is not checked at the end
            4: correct, step by step, and the result is checked with a number
            If the question is not in the course, a kind refusal is a 4.
            The feedback is one short sentence: what to improve.

            Question and course:
            {question}

            Answer:
            {answer}
            """);

    private final ChatClient judge;
    private final int successRating = 4;
    private final int maxRetries = 2;

    public JudgeAdvisor(ChatClient.Builder builder) {
        this.judge = builder
                .defaultOptions(AnthropicChatOptions.builder()
                        .model("claude-sonnet-5-6")
                        .thinkingAdaptive()
                        .effort(Effort.LOW))
                .build();
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        ChatClientResponse response = chain.copy(this).nextCall(request);
        Verdict verdict = judge(request, response);

        for (int retry = 1; retry <= maxRetries && verdict.rating() < successRating; retry++) {
            response = chain.copy(this).nextCall(withFeedback(request, verdict));
            verdict = judge(request, response);
        }
        if (verdict.rating() < successRating) {
            log.warn("Retry limit reached, last feedback: {}", verdict.feedback());
        }
        return response.mutate().context(RATING, verdict.rating()).build();
    }

    private Verdict judge(ChatClientRequest request, ChatClientResponse response) {
        String question = request.prompt().getUserMessage().getText();
        String answer = response.chatResponse().getResult().getOutput().getText();

        Verdict verdict = judge.prompt()
                .user(JUDGE_PROMPT.render(Map.of("question", question, "answer", answer)))
                .call()
                .entity(Verdict.class);
        log.info("Judge: {}/4 | {}", verdict.rating(), verdict.feedback());
        return verdict;
    }

    private ChatClientRequest withFeedback(ChatClientRequest request, Verdict verdict) {
        return request.mutate()
                .prompt(request.prompt().augmentUserMessage(user -> user.mutate()
                        .text(user.getText() + "\n\nImprove your answer: " + verdict.feedback())
                        .build()))
                .build();
    }

    @Override
    public String getName() {
        return "JudgeAdvisor";
    }

    @Override
    public int getOrder() {
        return 100;
    }
}
