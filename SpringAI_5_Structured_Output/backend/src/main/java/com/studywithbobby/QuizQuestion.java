package com.studywithbobby;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.List;

@JsonPropertyOrder({"question", "choices", "explanation", "answer"})
public record QuizQuestion(String question, List<String> choices, String explanation, int answer) {
}
