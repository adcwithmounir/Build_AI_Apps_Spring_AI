package com.studywithbobby;

import static org.assertj.core.api.Assertions.assertThat;

import com.anthropic.models.messages.OutputConfig.Effort;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.evaluation.FactCheckingEvaluator;
import org.springframework.ai.chat.evaluation.RelevancyEvaluator;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.evaluation.Evaluator;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.FileSystemResource;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CourseAnswersTests {

    private static final String QUESTION = "How do I expand (x + 3)²?";

    private final CourseAnswers answers;
    private final Evaluator relevancy;
    private final Evaluator factChecking;

    @Autowired
    CourseAnswersTests(CourseAnswers answers, ChatClient.Builder builder) {
        this.answers = answers;
        builder.defaultOptions(AnthropicChatOptions.builder()
                .model("claude-sonnet-5-6")
                .thinkingAdaptive()
                .effort(Effort.LOW));
        this.relevancy = new RelevancyEvaluator(builder);
        this.factChecking = FactCheckingEvaluator.builder(builder).build();
    }

    @BeforeAll
    static void loadTheCourse(@Autowired CourseLibrary library) {
        library.load("special-products", new FileSystemResource("../courses/special-products.md"));
    }

    @Test
    void theAnswerIsInLineWithTheCourse() {
        ChatClientResponse response = answers.respond("special-products", QUESTION);
        String answer = response.chatResponse().getResult().getOutput().getText();

        EvaluationRequest request = new EvaluationRequest(QUESTION, course(response), answer);

        assertThat(relevancy.evaluate(request).isPass()).as(answer).isTrue();
    }

    @Test
    void theCourseSupportsTheRightFormula() {
        List<Document> course = course(answers.respond("special-products", QUESTION));

        EvaluationRequest request = new EvaluationRequest(course, "(x + 3)² = x² + 6x + 9");

        assertThat(factChecking.evaluate(request).isPass()).isTrue();
    }

    @Test
    void theCourseDoesNotSupportTheWrongFormula() {
        List<Document> course = course(answers.respond("special-products", QUESTION));

        EvaluationRequest request = new EvaluationRequest(course, "(x + 3)² = x² + 9");

        assertThat(factChecking.evaluate(request).isPass()).isFalse();
    }

    private List<Document> course(ChatClientResponse response) {
        return response.chatResponse().getMetadata().get(RetrievalAugmentationAdvisor.DOCUMENT_CONTEXT);
    }
}
