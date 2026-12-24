package com.studywithbobby;

import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class SchoolTools {

    private static final Logger log = LoggerFactory.getLogger(SchoolTools.class);

    private final HomeworkService homeworkService;
    private final GradeService gradeService;

    public SchoolTools(HomeworkService homeworkService, GradeService gradeService) {
        this.homeworkService = homeworkService;
        this.gradeService = gradeService;
    }

    @Tool(description = "Get today's date and day of the week")
    public String today() {
        LocalDate today = LocalDate.now();
        log.info("Tool today");
        return today.getDayOfWeek() + " " + today;
    }

    @Tool(description = "List the student's homework: id, title, due date, and whether it is handed in")
    public List<Homework> getHomework(ToolContext context) {
        String student = (String) context.getContext().get("student");
        log.info("Tool getHomework for {}", student);
        return homeworkService.forStudent(student);
    }

    @Tool(description = "List the student's grades in the maths tests")
    public List<Grade> getGrades(ToolContext context) {
        String student = (String) context.getContext().get("student");
        log.info("Tool getGrades for {}", student);
        return gradeService.forStudent(student);
    }

    @Tool(description = "Check a solution of the equation a times x plus b equals c, by putting x back into it")
    public SolutionCheck checkSolution(
            @ToolParam(description = "The number in front of x") double a,
            @ToolParam(description = "The number added to a times x") double b,
            @ToolParam(description = "The number on the right side") double c,
            @ToolParam(description = "The value of x to check") double x) {
        double left = a * x + b;
        log.info("Tool checkSolution: {} * {} + {} = {} (c = {})", a, x, b, left, c);
        return new SolutionCheck(left, c, left == c);
    }

    public record SolutionCheck(double leftSide, double rightSide, boolean correct) {
    }
}
