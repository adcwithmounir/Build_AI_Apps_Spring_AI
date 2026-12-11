package com.studywithbobby;

import io.modelcontextprotocol.spec.McpSchema.GetPromptResult;
import io.modelcontextprotocol.spec.McpSchema.PromptMessage;
import io.modelcontextprotocol.spec.McpSchema.Role;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import java.util.Arrays;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpArg;
import org.springframework.ai.mcp.annotation.McpComplete;
import org.springframework.ai.mcp.annotation.McpPrompt;
import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class BobbyMcpServer {

    private final CourseService courseService;
    private final SchoolTools schoolTools;

    public BobbyMcpServer(CourseService courseService, SchoolTools schoolTools) {
        this.courseService = courseService;
        this.schoolTools = schoolTools;
    }

    @McpTool(name = "list_courses", description = "List the teacher's courses, with their id and title",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, openWorldHint = false))
    public List<String> listCourses() {
        return courseService.findAll().stream()
                .map(course -> course.id() + ": " + course.title())
                .toList();
    }

    @McpTool(name = "check_solution",
            description = "Check a solution of the equation a times x plus b equals c, by putting x back into it",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, openWorldHint = false))
    public SchoolTools.SolutionCheck checkSolution(
            @McpToolParam(description = "The number in front of x") double a,
            @McpToolParam(description = "The number added to a times x") double b,
            @McpToolParam(description = "The number on the right side") double c,
            @McpToolParam(description = "The value of x to check") double x) {
        return schoolTools.checkSolution(a, b, c, x);
    }

    @McpResource(uri = "course://{id}", name = "course", description = "The full text of one course")
    public String course(String id) {
        return courseService.findById(Long.valueOf(id)).text();
    }

    @McpPrompt(name = "explain_course", description = "Explain a course to a student, at their level")
    public GetPromptResult explainCourse(
            @McpArg(name = "id", description = "The id of the course", required = true) String id,
            @McpArg(name = "level", description = "starting, practising or confident", required = true) String level) {
        Course course = courseService.findById(Long.valueOf(id));
        Level chosen = Level.valueOf(level.toUpperCase());
        String text = "Explain this maths course to a student aged 13 to 15. " + chosen.rules()
                + "\n\n" + course.title() + "\n" + course.text();
        PromptMessage message = PromptMessage.builder(Role.USER, TextContent.builder(text).build()).build();
        return GetPromptResult.builder(List.of(message))
                .description("Explain " + course.title())
                .build();
    }

    @McpComplete(prompt = "explain_course")
    public List<String> completeLevel(String prefix) {
        return Arrays.stream(Level.values())
                .map(level -> level.name().toLowerCase())
                .filter(name -> name.startsWith(prefix.toLowerCase()))
                .toList();
    }
}
