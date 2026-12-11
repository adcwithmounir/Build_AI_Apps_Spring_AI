package com.studywithbobby;

import java.util.List;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/library")
@CrossOrigin(origins = "http://localhost:5173")
public class LibraryController {

    private final CourseLibrary library;

    public LibraryController(CourseLibrary library) {
        this.library = library;
    }

    @PostMapping
    public LibraryFile load(@RequestParam String course, @RequestParam MultipartFile file) {
        return library.load(course, file.getResource());
    }

    @GetMapping("/search")
    public List<CoursePart> search(@RequestParam String course, @RequestParam String question) {
        return library.search(course, question);
    }
}
