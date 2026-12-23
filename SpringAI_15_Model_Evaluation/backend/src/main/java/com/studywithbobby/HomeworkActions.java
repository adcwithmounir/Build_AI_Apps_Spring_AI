package com.studywithbobby;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class HomeworkActions {

    private static final Logger log = LoggerFactory.getLogger(HomeworkActions.class);

    private final HomeworkService homeworkService;

    public HomeworkActions(HomeworkService homeworkService) {
        this.homeworkService = homeworkService;
    }

    @Tool(description = "Mark one of the student's homework as handed in", requiresConfirmation = true)
    public Homework handInHomework(@ToolParam(description = "The id of the homework") int id, ToolContext context) {
        String student = (String) context.getContext().get("student");
        log.info("Tool handInHomework {} for {}", id, student);
        return homeworkService.handIn(student, id);
    }
}
