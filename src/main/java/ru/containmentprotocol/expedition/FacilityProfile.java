package ru.containmentprotocol.expedition;

import java.util.Locale;

/** Selectable research-complex profiles. Only profiles with implemented gameplay are available. */
public enum FacilityProfile {
    BIOS("bios", "BIOS", true),
    GENESIS("genesis", "GENESIS", true),
    MEDEA("medea", "MEDEA", false),
    ZERO("zero", "ZERO", false);

    private final String id;
    private final String displayName;
    private final boolean available;

    FacilityProfile(String id, String displayName, boolean available) {
        this.id = id;
        this.displayName = displayName;
        this.available = available;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public boolean isAvailable() { return available; }

    public static FacilityProfile byId(String id) {
        if (id == null) return BIOS;
        String normalized = id.toLowerCase(Locale.ROOT);
        for (FacilityProfile profile : values()) {
            if (profile.id.equals(normalized)) return profile;
        }
        return null;
    }
}
