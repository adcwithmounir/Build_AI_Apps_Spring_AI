package com.studywithbobby;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.decision.DecisionModel;
import org.springframework.ai.decision.DecisionPrompt;
import org.springframework.ai.decision.answer.ChoiceAnswer;
import org.springframework.ai.decision.question.ChoiceQuestion;
import org.springframework.ai.moderation.ModerationModel;
import org.springframework.ai.moderation.ModerationPrompt;
import org.springframework.ai.moderation.ModerationResult;
import org.springframework.stereotype.Service;

@Service
public class MessageCheck {

    private static final Logger log = LoggerFactory.getLogger(MessageCheck.class);

    private final ModerationModel moderationModel;
    private final DecisionModel decisionModel;

    public MessageCheck(ModerationModel moderationModel, DecisionModel decisionModel) {
        this.moderationModel = moderationModel;
        this.decisionModel = decisionModel;
    }

    public Optional<String> refusal(String message, List<Message> history) {
        ModerationResult moderation = moderationModel.call(new ModerationPrompt(message))
                .getResult().getOutput().getResults().getFirst();
        log.info("Moderation: flagged={} | harassment={}", moderation.isFlagged(),
                String.format("%.2f", moderation.getCategoryScores().getHarassment()));
        if (moderation.isFlagged()) {
            return Optional.of("Let's keep our words kind. I'm here to help you with maths!");
        }

        List<Message> conversation = new ArrayList<>(history);
        conversation.add(new UserMessage(message));

        ChoiceAnswer topic = decisionModel.call(DecisionPrompt.builder()
                .conversation(conversation)
                .question("topic", ChoiceQuestion.builder()
                        .text("What is the student's message about?")
                        .option("course", "The maths course, or an exercise about it")
                        .option("homework", "Due dates, grades or work to hand in")
                        .option("other", "Anything else")
                        .build())
                .build()).getChoice("topic");
        log.info("Topic: {} ({})", topic.getValue(), topic.getProbability());

        return switch (topic.getValue()) {
            case "course" -> Optional.empty();
            case "homework" -> Optional.of("Homework and grades are coming soon. For now, ask me about the course!");
            default -> Optional.of("I can only help with your maths course. What would you like to understand?");
        };
    }
}
