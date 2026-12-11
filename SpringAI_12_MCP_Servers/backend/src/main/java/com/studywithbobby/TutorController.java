package com.studywithbobby;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/tutor/{courseId}")
@CrossOrigin(origins = "http://localhost:5173")
public class TutorController {

    private final TutorService tutorService;
    private final QuestionBank questionBank;

    public TutorController(TutorService tutorService, QuestionBank questionBank) {
        this.tutorService = tutorService;
        this.questionBank = questionBank;
    }

    @PostMapping("/ask")
    public Reply ask(@PathVariable Long courseId, @RequestBody Question question) {
        return tutorService.ask(courseId, question.text(), question.guide(), question.student());
    }

    @PostMapping("/decide")
    public Reply decide(@PathVariable Long courseId, @RequestParam String student, @RequestParam boolean allow) {
        return tutorService.decide(courseId, student, allow);
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_PLAIN_VALUE)
    public Flux<String> stream(@PathVariable Long courseId, @RequestBody Question question) {
        return tutorService.askStream(courseId, question.text(), question.guide(), question.student());
    }

    @PostMapping(value = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String photo(@PathVariable Long courseId, @RequestParam String text,
                        @RequestParam boolean guide, @RequestParam MultipartFile photo) {
        return tutorService.askAboutPhoto(courseId, text, guide, photo);
    }

    @PostMapping("/similar")
    public SimilarQuestion similar(@PathVariable Long courseId, @RequestBody Question question) {
        return questionBank.findSimilar(courseId, question.text());
    }

    @GetMapping("/history")
    public History history(@PathVariable Long courseId, @RequestParam String student) {
        return tutorService.history(courseId, student);
    }

    @DeleteMapping("/history")
    public void forget(@PathVariable Long courseId, @RequestParam String student) {
        tutorService.forget(courseId, student);
    }
}
