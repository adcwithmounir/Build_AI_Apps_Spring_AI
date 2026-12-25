package com.studywithbobby;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
public class EquationTool {

    private static final Logger log = LoggerFactory.getLogger(EquationTool.class);

    @Tool(description = "Put x into the equation a x + b = c x + d, and return the value of each side")
    public Sides bothSides(double a, double b, double c, double d, double x) {
        Sides sides = new Sides(a * x + b, c * x + d);
        log.info("Tool bothSides: {}x + {} = {}x + {} with x = {} -> {}", a, b, c, d, x, sides);
        return sides;
    }

    public record Sides(double left, double right) {
    }
}
