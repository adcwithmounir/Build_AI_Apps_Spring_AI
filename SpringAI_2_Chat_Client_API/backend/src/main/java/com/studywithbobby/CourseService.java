package com.studywithbobby;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class CourseService {

    private final List<Course> courses = new ArrayList<>();
    private final ChatClient chatClient;

    public CourseService(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    public Course add(String title, String text) {
        Course course = new Course((long) courses.size() + 1, title, text);
        courses.add(course);
        return course;
    }

    public List<Course> findAll() {
        return courses;
    }

    public Course findById(Long id) {
        return courses.stream()
                .filter(c -> c.id().equals(id))
                .findFirst()
                .orElseThrow(NoSuchElementException::new);
    }

    public String explain(Long id) {
        Course course = findById(id);

        String prompt = """
                You are Bobby, a kind tutor for students aged 13 to 15.
                Explain this course simply, in under 200 words.
                Use short sentences and one small example.
                Answer in plain text, without Markdown.

                Course:
                """ + course.text();

        return chatClient.prompt()
                .user(prompt)
                .call()
                .content();
    }
}
