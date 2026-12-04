package com.studywithbobby;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;

public class GuideAdvisor implements BaseAdvisor {

    public static final String GUIDE = "guide";

    private static final Logger log = LoggerFactory.getLogger(GuideAdvisor.class);

    private static final String GUIDE_RULES = """

            Guide mode is on. This rule wins over the rules above.
            Never give the final answer, even if the student asks for it.
            Give only the next small step, as a hint.
            End with one short question, so the student tries that step alone.
            """;

    @Override
    public ChatClientRequest before(ChatClientRequest request, AdvisorChain chain) {
        if (!Boolean.TRUE.equals(request.context().get(GUIDE))) {
            return request;
        }
        log.info("Guide mode: hint rules added");
        return request.mutate()
                .prompt(request.prompt().augmentSystemMessage(
                        system -> system.mutate().text(system.getText() + GUIDE_RULES).build()))
                .build();
    }

    @Override
    public ChatClientResponse after(ChatClientResponse response, AdvisorChain chain) {
        return response;
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
