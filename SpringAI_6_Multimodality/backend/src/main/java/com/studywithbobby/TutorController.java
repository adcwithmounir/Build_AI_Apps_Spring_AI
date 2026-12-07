package com.studywithbobby;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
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

    public TutorController(TutorService tutorService) {
        this.tutorService = tutorService;
    }

    @PostMapping("/ask")
    public String ask(@PathVariable Long courseId, @RequestBody Question question) {
        return tutorService.ask(courseId, question.text(), question.guide());
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_PLAIN_VALUE)
    public Flux<String> stream(@PathVariable Long courseId, @RequestBody Question question) {
        return tutorService.askStream(courseId, question.text(), question.guide());
    }

    @PostMapping(value = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String photo(@PathVariable Long courseId, @RequestParam String text,
                        @RequestParam boolean guide, @RequestParam MultipartFile photo) {
        return tutorService.askAboutPhoto(courseId, text, guide, photo);
    }
}
