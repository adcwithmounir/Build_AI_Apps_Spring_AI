package com.studywithbobby;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.decision.DecisionModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter;
import org.springframework.ai.rag.postretrieval.document.DecisionDocumentFilter;
import org.springframework.ai.rag.preretrieval.query.transformation.QueryTransformer;
import org.springframework.ai.rag.preretrieval.query.transformation.RewriteQueryTransformer;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

@Service
public class CourseAnswers {

    private static final Logger log = LoggerFactory.getLogger(CourseAnswers.class);

    private static final PromptTemplate NOT_IN_THE_COURSE = new PromptTemplate("""
            The student's question is not in their course.
            Say kindly, in one or two sentences, that it is not in the course,
            and invite them to ask a question about the course.
            """);

    private final ChatClient chatClient;

    public CourseAnswers(ChatClient.Builder builder, VectorStore vectorStore, DecisionModel decisionModel,
                         JudgeAdvisor judge) {
        ChatClient.Builder rewriter = builder.build().mutate()
                .defaultOptions(AnthropicChatOptions.builder().thinkingDisabled());

        QueryTransformer rewrite = RewriteQueryTransformer.builder()
                .chatClientBuilder(rewriter)
                .build();

        QueryTransformer showQuery = query -> {
            log.info("Search query: {}", query.text());
            return query;
        };

        VectorStoreDocumentRetriever retriever = VectorStoreDocumentRetriever.builder()
                .vectorStore(vectorStore)
                .similarityThreshold(0.4)
                .topK(4)
                .build();

        RetrievalAugmentationAdvisor rag = RetrievalAugmentationAdvisor.builder()
                .queryTransformers(rewrite, showQuery)
                .documentRetriever(retriever)
                .documentPostProcessors(DecisionDocumentFilter.builder(decisionModel).build())
                .queryAugmenter(ContextualQueryAugmenter.builder()
                        .emptyContextPromptTemplate(NOT_IN_THE_COURSE)
                        .build())
                .build();

        this.chatClient = builder
                .defaultSystem("""
                        You are Bobby, a kind tutor for students aged 13 to 15.
                        Explain step by step, with short sentences.
                        Answer in plain text, without Markdown, in under 120 words.
                        """)
                .defaultOptions(AnthropicChatOptions.builder().thinkingDisabled())
                .defaultAdvisors(rag, judge)
                .build();
    }

    public ChatClientResponse respond(String course, String question) {
        return respond(course, question, "tests");
    }

    public ChatClientResponse respond(String course, String question, String student) {
        return chatClient.prompt()
                .user(question)
                .advisors(a -> a.param(VectorStoreDocumentRetriever.FILTER_EXPRESSION,
                                new FilterExpressionBuilder().eq("course", course).build())
                        .param(StudentTokens.STUDENT, student))
                .call()
                .chatClientResponse();
    }

    public CourseAnswer ask(String course, String question, String student) {
        ChatClientResponse reply = respond(course, question, student);
        ChatResponse response = reply.chatResponse();

        List<Document> documents = response.getMetadata().get(RetrievalAugmentationAdvisor.DOCUMENT_CONTEXT);
        List<String> sources = documents.stream()
                .map(this::source)
                .distinct()
                .toList();
        log.info("{} parts used | tokens: {}", documents.size(), response.getMetadata().getUsage().getTotalTokens());
        return new CourseAnswer(response.getResult().getOutput().getText(), sources,
                (int) reply.context().get(JudgeAdvisor.RATING));
    }

    private String source(Document part) {
        var metadata = part.getMetadata();
        if (metadata.containsKey("page_number")) {
            return metadata.get("file") + ", page " + metadata.get("page_number");
        }
        return metadata.get("file") + " › " + metadata.get("title");
    }
}
