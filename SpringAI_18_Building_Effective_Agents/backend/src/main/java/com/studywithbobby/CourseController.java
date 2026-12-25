package com.studywithbobby;

import java.util.List;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/courses")
@CrossOrigin(origins = "http://localhost:5173")
public class CourseController {

    private final CourseService courseService;
    private final LessonPackWorkflow lessonPackWorkflow;

    public CourseController(CourseService courseService, LessonPackWorkflow lessonPackWorkflow) {
        this.courseService = courseService;
        this.lessonPackWorkflow = lessonPackWorkflow;
    }

    @PostMapping
    public Course add(@RequestBody Course course) {
        return courseService.add(course.title(), course.text());
    }

    @GetMapping
    public List<Course> findAll() {
        return courseService.findAll();
    }

    @PostMapping("/{id}/explain")
    public Explanation explain(@PathVariable Long id, @RequestParam Level level) {
        return courseService.explain(id, level);
    }

    @PostMapping("/{id}/quiz")
    public Quiz quiz(@PathVariable Long id, @RequestParam(defaultValue = "5") int count) {
        return courseService.quiz(id, count);
    }

    @PostMapping("/{id}/illustration")
    public Illustration illustrate(@PathVariable Long id) {
        return courseService.illustrate(id);
    }

    @PostMapping("/{id}/lesson-pack")
    public LessonPack lessonPack(@PathVariable Long id) {
        return lessonPackWorkflow.prepare(id);
    }
}
