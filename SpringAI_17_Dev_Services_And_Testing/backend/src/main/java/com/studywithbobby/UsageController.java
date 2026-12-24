package com.studywithbobby;

import java.util.Map;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
public class UsageController {

    private final StudentTokens studentTokens;

    public UsageController(StudentTokens studentTokens) {
        this.studentTokens = studentTokens;
    }

    @GetMapping("/api/usage")
    public Map<String, Long> tokensPerStudent() {
        return studentTokens.perStudent();
    }
}
