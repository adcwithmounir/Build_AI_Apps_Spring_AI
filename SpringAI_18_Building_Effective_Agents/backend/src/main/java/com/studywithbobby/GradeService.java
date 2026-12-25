package com.studywithbobby;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class GradeService {

    private final Map<String, List<Grade>> grades = Map.of(
            "Lina", List.of(new Grade("One-step equations", 16, 20), new Grade("Two-step equations", 12, 20)),
            "Sam", List.of(new Grade("One-step equations", 14, 20), new Grade("Two-step equations", 15, 20)));

    public List<Grade> forStudent(String student) {
        return grades.getOrDefault(student, List.of());
    }
}
