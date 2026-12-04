package com.studywithbobby;

public record Explanation(String text, String model, Integer promptTokens, Integer completionTokens, Integer totalTokens) {
}
