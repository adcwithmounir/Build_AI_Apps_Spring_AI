package com.studywithbobby;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class HomeworkService {

    private final Map<String, List<Homework>> homework = new ConcurrentHashMap<>();

    public HomeworkService() {
        LocalDate today = LocalDate.now();
        homework.put("Lina", List.of(
                new Homework(1, "Exercise sheet 3: equations with brackets", today.plusDays(2), false),
                new Homework(2, "Word problems: ages and prices", today.plusDays(3), false),
                new Homework(3, "Correct the quiz on one-step equations", today.minusDays(1), true)));
        homework.put("Sam", List.of(
                new Homework(4, "Exercise sheet 3: equations with brackets", today.plusDays(2), false)));
    }

    public List<Homework> forStudent(String student) {
        return homework.getOrDefault(student, List.of());
    }

    public Homework handIn(String student, int id) {
        Homework done = forStudent(student).stream()
                .filter(h -> h.id() == id)
                .findFirst()
                .map(h -> new Homework(h.id(), h.title(), h.due(), true))
                .orElseThrow(() -> new IllegalArgumentException("No homework " + id + " for " + student));
        homework.put(student, forStudent(student).stream()
                .map(h -> h.id() == id ? done : h)
                .toList());
        return done;
    }
}
