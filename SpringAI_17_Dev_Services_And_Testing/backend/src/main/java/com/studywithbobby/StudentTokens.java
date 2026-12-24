package com.studywithbobby;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
import io.micrometer.observation.ObservationView;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.ai.chat.client.observation.ChatClientObservationContext;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.observation.ChatModelObservationContext;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class StudentTokens implements ObservationHandler<ChatModelObservationContext> {

    public static final String STUDENT = "student";
    private static final String METER = "bobby.student.tokens";

    private final ObjectProvider<MeterRegistry> registry;

    public StudentTokens(ObjectProvider<MeterRegistry> registry) {
        this.registry = registry;
    }

    @Override
    public boolean supportsContext(Observation.Context context) {
        return context instanceof ChatModelObservationContext;
    }

    @Override
    public void onStop(ChatModelObservationContext context) {
        ChatResponse response = context.getResponse();
        String student = studentOf(context);
        if (response == null || student == null) {
            return;
        }
        Usage usage = response.getMetadata().getUsage();
        Counter.builder(METER)
                .tag(STUDENT, student)
                .register(registry.getObject())
                .increment(usage.getTotalTokens());
    }

    private String studentOf(Observation.ContextView context) {
        ObservationView parent = context.getParentObservation();
        while (parent != null) {
            if (parent.getContextView() instanceof ChatClientObservationContext client
                    && client.getRequest().context().get(STUDENT) instanceof String student) {
                return student;
            }
            parent = parent.getContextView().getParentObservation();
        }
        return null;
    }

    public Map<String, Long> perStudent() {
        Map<String, Long> tokens = new TreeMap<>();
        registry.getObject().find(METER).counters()
                .forEach(c -> tokens.put(c.getId().getTag(STUDENT), (long) c.count()));
        return tokens;
    }
}
