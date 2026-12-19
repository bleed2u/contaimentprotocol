package ru.containmentprotocol.expedition;

public enum ExpeditionPhase {
    IDLE("idle", false),
    PREPARATION("preparation", false),
    DEPLOYMENT("deployment", true),
    EXPLORATION("exploration", true),
    EXTRACTION("extraction", true),
    RESULTS("results", false),
    TEAM_WIPE("team_wipe", false);

    private final String id;
    private final boolean active;

    ExpeditionPhase(String id, boolean active) {
        this.id = id;
        this.active = active;
    }

    public String id() { return id; }
    public boolean isActive() { return active; }

    public static ExpeditionPhase byId(String id) {
        for (ExpeditionPhase phase : values()) {
            if (phase.id.equalsIgnoreCase(id)) return phase;
        }
        return IDLE;
    }
}
