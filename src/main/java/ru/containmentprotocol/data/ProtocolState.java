package ru.containmentprotocol.data;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import ru.containmentprotocol.economy.SampleRegistry;
import ru.containmentprotocol.expedition.ExpeditionPhase;

import java.util.HashMap;
import java.util.Map;

public class ProtocolState extends PersistentState {
    private static final String STORAGE_KEY = "containment_protocol_state";

    private ExpeditionPhase phase = ExpeditionPhase.IDLE;
    private int teamMoney = 500;
    private int quota = 1500;
    private int expeditionTicks = 0;
    private int expeditionNumber = 0;
    private int threatLevel = 0;
    private final Map<String, Integer> samples = new HashMap<>();

    public static ProtocolState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(
                ProtocolState::fromNbt, ProtocolState::new, STORAGE_KEY);
    }

    public ExpeditionPhase getPhase() { return phase; }
    public int getTeamMoney() { return teamMoney; }
    public int getQuota() { return quota; }
    public int getExpeditionTicks() { return expeditionTicks; }
    public int getExpeditionNumber() { return expeditionNumber; }
    public int getThreatLevel() { return threatLevel; }
    public Map<String, Integer> getSamples() { return Map.copyOf(samples); }

    public void startExpedition() {
        phase = ExpeditionPhase.PREPARATION;
        expeditionTicks = 0;
        threatLevel = 0;
        samples.clear();
        expeditionNumber++;
        markDirty();
        phase = ExpeditionPhase.DEPLOYMENT;
        markDirty();
    }

    public void beginExploration() {
        if (phase == ExpeditionPhase.DEPLOYMENT) {
            phase = ExpeditionPhase.EXPLORATION;
            markDirty();
        }
    }

    public void beginExtraction() {
        if (phase == ExpeditionPhase.EXPLORATION || phase == ExpeditionPhase.DEPLOYMENT) {
            phase = ExpeditionPhase.EXTRACTION;
            markDirty();
        }
    }

    public void finishExpedition() {
        phase = ExpeditionPhase.RESULTS;
        markDirty();
    }

    public void resetExpedition() {
        phase = ExpeditionPhase.IDLE;
        expeditionTicks = 0;
        threatLevel = 0;
        samples.clear();
        markDirty();
    }

    public void tickExpedition() {
        expeditionTicks++;
        if (expeditionTicks % 1200 == 0 && threatLevel < 100) {
            threatLevel = Math.min(100, threatLevel + 1);
            markDirty();
        }
    }

    public void addMoney(int amount) {
        teamMoney = Math.max(0, teamMoney + amount);
        markDirty();
    }

    public void setMoney(int amount) {
        teamMoney = Math.max(0, amount);
        markDirty();
    }

    public void setQuota(int amount) {
        quota = Math.max(0, amount);
        markDirty();
    }

    public boolean addSample(String id, int count) {
        if (SampleRegistry.get(id) == null || count <= 0) return false;
        samples.merge(id.toLowerCase(), count, Integer::sum);
        markDirty();
        return true;
    }

    public int sellSamples() {
        int total = 0;
        for (Map.Entry<String, Integer> entry : samples.entrySet()) {
            SampleRegistry.SampleType type = SampleRegistry.get(entry.getKey());
            if (type != null) total += type.value() * entry.getValue();
        }
        if (total > 0) {
            teamMoney += total;
            samples.clear();
            markDirty();
        }
        return total;
    }

    public int getCargoValue() {
        int total = 0;
        for (Map.Entry<String, Integer> entry : samples.entrySet()) {
            SampleRegistry.SampleType type = SampleRegistry.get(entry.getKey());
            if (type != null) total += type.value() * entry.getValue();
        }
        return total;
    }

    public String getHudLine() {
        return "§c[CONTAINMENT] §f" + phase.id().toUpperCase()
                + " §8| §6$" + teamMoney + " §8| §eКВОТА $" + quota
                + " §8| §bУГРОЗА " + threatLevel + "%";
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        nbt.putString("Phase", phase.id());
        nbt.putInt("TeamMoney", teamMoney);
        nbt.putInt("Quota", quota);
        nbt.putInt("ExpeditionTicks", expeditionTicks);
        nbt.putInt("ExpeditionNumber", expeditionNumber);
        nbt.putInt("ThreatLevel", threatLevel);
        NbtCompound sampleNbt = new NbtCompound();
        samples.forEach(sampleNbt::putInt);
        nbt.put("Samples", sampleNbt);
        return nbt;
    }

    public static ProtocolState fromNbt(NbtCompound nbt) {
        ProtocolState state = new ProtocolState();
        state.phase = ExpeditionPhase.byId(nbt.getString("Phase"));
        state.teamMoney = nbt.getInt("TeamMoney");
        state.quota = nbt.getInt("Quota");
        state.expeditionTicks = nbt.getInt("ExpeditionTicks");
        state.expeditionNumber = nbt.getInt("ExpeditionNumber");
        state.threatLevel = nbt.getInt("ThreatLevel");
        NbtCompound sampleNbt = nbt.getCompound("Samples");
        for (String key : sampleNbt.getKeys()) {
            state.samples.put(key, sampleNbt.getInt(key));
        }
        return state;
    }
}
