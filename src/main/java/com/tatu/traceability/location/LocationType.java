package com.tatu.traceability.location;

public enum LocationType {
    AMBIENT("Ambiente"),
    REFRIGERATED("Refrigerado");

    private final String displayName;

    LocationType(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
