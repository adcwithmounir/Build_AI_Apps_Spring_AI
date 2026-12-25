package com.studywithbobby;

import java.util.List;

public record LessonPack(SummarySheet sheet, List<CheckedExercise> exercises) {

    public record SummarySheet(String title, List<String> keyPoints, String commonMistake) {
    }

    public record Plan(String reason, List<Task> tasks) {
    }

    public record Task(String topic, Level level) {
    }

    public record Exercise(String question, List<String> steps, String answer) {
    }

    public record Review(String feedback, boolean passed) {
    }

    public record CheckedExercise(Task task, Exercise exercise, int rounds, boolean passed) {
    }
}
