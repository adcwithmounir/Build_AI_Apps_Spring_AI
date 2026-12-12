package com.studywithbobby;

import java.util.Map;

public record CoursePart(String text, Double score, Map<String, Object> metadata) {
}
