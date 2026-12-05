package com.studywithbobby;

import java.util.List;

public record Quiz(String title, List<QuizQuestion> questions) {
}
