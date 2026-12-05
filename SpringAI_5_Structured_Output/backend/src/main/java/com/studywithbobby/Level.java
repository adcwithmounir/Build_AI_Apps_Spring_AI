package com.studywithbobby;

public enum Level {

    STARTING("just starting", "Use everyday words, very small steps and one easy example."),
    PRACTISING("practising", "Use the words of the course, normal steps and one example with brackets."),
    CONFIDENT("confident", "Be brief, give one harder example and end with a challenge.");

    private final String label;
    private final String rules;

    Level(String label, String rules) {
        this.label = label;
        this.rules = rules;
    }

    public String label() {
        return label;
    }

    public String rules() {
        return rules;
    }
}
