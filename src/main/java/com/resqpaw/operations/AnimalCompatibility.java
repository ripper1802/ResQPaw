package com.resqpaw.operations;

public enum AnimalCompatibility {
    GOOD_WITH_CHILDREN("Good with children"),
    GOOD_WITH_DOGS("Good with dogs"),
    GOOD_WITH_CATS("Good with cats"),
    ACTIVE_HOME("Active home"),
    QUIET_HOME("Quiet home"),
    FIRST_TIME_OWNERS("First-time owners");

    private final String label;

    AnimalCompatibility(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
