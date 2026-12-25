package com.studywithbobby;

import com.studywithbobby.LessonPack.CheckedExercise;
import com.studywithbobby.LessonPack.Exercise;
import com.studywithbobby.LessonPack.Plan;
import com.studywithbobby.LessonPack.Review;
import com.studywithbobby.LessonPack.SummarySheet;
import com.studywithbobby.LessonPack.Task;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Service;

@Service
public class LessonPackWorkflow {

    private static final Logger log = LoggerFactory.getLogger(LessonPackWorkflow.class);

    private static final int MAX_TASKS = 6;
    private static final int MAX_ROUNDS = 3;

    private static final String SHEET = """
            Write a summary sheet of this course: one key point for each kind
            of equation, in one short sentence, and one common mistake.

            {course}
            """;

    private static final String PLAN = """
            Here is the summary sheet of a course:
            {sheet}

            Decide which exercises the students need: one for each kind of problem
            in the sheet, from the easiest to the hardest, six at most.
            For each one, give the topic in a few words, and the level.
            """;

    private static final String EXERCISE = """
            Write one exercise for students who are {level}.
            Topic: {topic}
            The course: {sheet}

            Solve it in short steps, then give the answer.
            {feedback}
            """;

    private static final String REVIEW = """
            Check this exercise and its answer key, before a teacher uses them.
            1. Use the tool to put the answer back into the equation: both sides must be equal.
            2. Each step is one operation, and shows the new equation. Five steps at most.
            3. The last step is the check, with numbers.
            If one point is missing, it does not pass. Feedback: one short sentence.

            {exercise}
            """;

    private final CourseService courseService;
    private final AsyncTaskExecutor executor;
    private final ChatClient writer;
    private final ChatClient checker;

    public LessonPackWorkflow(CourseService courseService, AsyncTaskExecutor executor,
                              ChatClient.Builder writer, ChatClient.Builder checker, EquationTool equationTool) {
        this.courseService = courseService;
        this.executor = executor;
        this.writer = writer
                .defaultSystem("You help a maths teacher. Her students are 13 to 15. Plain text, simple words.")
                .build();
        this.checker = checker
                .defaultTools(equationTool)
                .build();
    }

    public LessonPack prepare(Long courseId) {
        Course course = courseService.findById(courseId);

        SummarySheet sheet = writer.prompt()
                .user(u -> u.text(SHEET).param("course", course.text()))
                .call()
                .entity(SummarySheet.class, spec -> spec.validateSchema());

        Plan plan = writer.prompt()
                .user(u -> u.text(PLAN).param("sheet", sheet))
                .call()
                .entity(Plan.class, spec -> spec.validateSchema());
        log.info("Plan: {} exercises | {}", plan.tasks().size(), plan.reason());

        List<CompletableFuture<CheckedExercise>> workers = plan.tasks().stream()
                .limit(MAX_TASKS)
                .map(task -> executor.submitCompletable(() -> work(sheet, task))
                        .exceptionally(error -> skip(task, error)))
                .toList();
        List<CheckedExercise> exercises = workers.stream()
                .map(CompletableFuture::join)
                .filter(Objects::nonNull)
                .toList();
        return new LessonPack(sheet, exercises);
    }

    private CheckedExercise work(SummarySheet sheet, Task task) {
        String feedback = "";
        for (int round = 1; ; round++) {
            Exercise exercise = write(sheet, task, feedback);
            Review review = review(exercise);
            log.info("{} | round {} | passed: {} | {}", task.topic(), round, review.passed(), review.feedback());
            if (review.passed() || round == MAX_ROUNDS) {
                return new CheckedExercise(task, exercise, round, review.passed());
            }
            feedback = "Your last version: " + exercise + "\nImprove it: " + review.feedback();
        }
    }

    private CheckedExercise skip(Task task, Throwable error) {
        log.warn("{} | skipped: {}", task.topic(), error.getMessage());
        return null;
    }

    private Exercise write(SummarySheet sheet, Task task, String feedback) {
        return writer.prompt()
                .user(u -> u.text(EXERCISE)
                        .param("level", task.level().label())
                        .param("topic", task.topic())
                        .param("sheet", sheet)
                        .param("feedback", feedback))
                .call()
                .entity(Exercise.class, spec -> spec.validateSchema());
    }

    private Review review(Exercise exercise) {
        return checker.prompt()
                .user(u -> u.text(REVIEW).param("exercise", exercise))
                .call()
                .entity(Review.class, spec -> spec.validateSchema());
    }
}
