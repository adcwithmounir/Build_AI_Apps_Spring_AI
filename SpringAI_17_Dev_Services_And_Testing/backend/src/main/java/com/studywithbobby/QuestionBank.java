package com.studywithbobby;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

@Service
public class QuestionBank {

    private static final Logger log = LoggerFactory.getLogger(QuestionBank.class);

    private static final double SIMILAR = 0.45;

    private final EmbeddingModel embeddingModel;
    private final List<SavedQuestion> questions = new ArrayList<>();

    public QuestionBank(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public SimilarQuestion findSimilar(Long courseId, String text) {
        float[] vector = embeddingModel.embed(text);

        SimilarQuestion best = questions.stream()
                .filter(q -> q.courseId().equals(courseId))
                .map(q -> new SimilarQuestion(q.text(), cosineSimilarity(vector, q.vector())))
                .max(Comparator.comparingDouble(SimilarQuestion::score))
                .orElse(null);

        questions.add(new SavedQuestion(courseId, text, vector));
        log.info("Embedding: {} numbers | closest: {}", vector.length, best);

        return best != null && best.score() >= SIMILAR ? best : null;
    }

    static double cosineSimilarity(float[] a, float[] b) {
        double dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    record SavedQuestion(Long courseId, String text, float[] vector) {
    }
}
