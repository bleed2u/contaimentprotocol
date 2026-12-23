package ru.containmentprotocol.data;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;
import ru.containmentprotocol.economy.SampleRegistry;
import ru.containmentprotocol.expedition.ExpeditionPhase;
import ru.containmentprotocol.expedition.FacilityProfile;
import ru.containmentprotocol.item.ModItems;

import java.util.HashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

public class ProtocolState extends PersistentState {
    private static final String STORAGE_KEY = "containment_protocol_state";
    private ExpeditionPhase phase = ExpeditionPhase.IDLE;
    private int teamMoney = 500;
    private int quota = 1500;
    private int expeditionTicks = 0;
    private int expeditionNumber = 0;
    private int threatLevel = 0;
    private int extractionTicks = 0;
    private int lastPayout = 0;
    private boolean quotaMet = false;
    private int difficultyLevel = 1;
    private boolean facilityPowerOnline = true;
    private boolean facilityLockdown = false;
    private boolean cameraSystemOnline = true;
    private String activeMajorEvent = "";
    private int majorEventTicks = 0;
    private int genesisPurificationTicks = 0;
    private boolean bossDefeated = false;
    private boolean quotaAuto = true;
    private boolean lastQuotaMissed = false;
    private String codeWord = "";
    // Contracts: a bonus job per expedition; forced by the organisation after a missed quota.
    private final Map<String, Integer> upgrades = new HashMap<>();
    private final Map<String, String> statNames = new HashMap<>();
    private final Map<String, int[]> stats = new HashMap<>();   // downs, revives, deaths
    private final Set<String> studied = new HashSet<>();
    private String researchRequest = "";
    private boolean deliveryPending;
    private boolean hubBuilt;
    private String contractSample = "";
    private int contractCount = 0;
    private int contractReward = 0;
    private boolean contractForced = false;
    private String contractResult = "";
    private String ending = "";
    private FacilityProfile facilityProfile = FacilityProfile.BIOS;
    private final Map<String, Integer> samples = new HashMap<>();
    private final Set<Long> lootCrates = new HashSet<>();
    private final Set<Long> lootedCrates = new HashSet<>();
    private final Map<Long, Integer> securedDoors = new HashMap<>();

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
    public int getExtractionTicks() { return extractionTicks; }
    public int getLastPayout() { return lastPayout; }
    public boolean isQuotaMet() { return quotaMet; }
    public int getDifficultyLevel() { return difficultyLevel; }
    public boolean isFacilityPowerOnline() { return facilityPowerOnline; }
    public boolean isFacilityLockdown() { return facilityLockdown; }
    public boolean isCameraSystemOnline() { return cameraSystemOnline; }
    public String getActiveMajorEvent() { return activeMajorEvent; }
    public int getMajorEventTicks() { return majorEventTicks; }
    public boolean isGenesisPurificationActive() { return genesisPurificationTicks > 0; }
    public int getGenesisPurificationSeconds() { return genesisPurificationTicks / 20; }
    public void activateGenesisPurification(int ticks) { genesisPurificationTicks = Math.max(genesisPurificationTicks, ticks); markDirty(); }
    public void setCameraSystemOnline(boolean online) { cameraSystemOnline = online; markDirty(); }
    public void beginMajorEvent(String id, int durationTicks) { activeMajorEvent = id == null ? "" : id; majorEventTicks = Math.max(0, durationTicks); markDirty(); }
    public void tickMajorEvent() { if (majorEventTicks > 0) { majorEventTicks--; if (majorEventTicks == 0 && !activeMajorEvent.equals("power_outage") && !activeMajorEvent.equals("lockdown")) activeMajorEvent = ""; if (majorEventTicks % 20 == 0 || majorEventTicks == 0) markDirty(); } }
    public void clearMajorEvent() { activeMajorEvent = ""; majorEventTicks = 0; markDirty(); }
    public FacilityProfile getFacilityProfile() { return facilityProfile; }
    public static final int[] QUOTA_TABLE = {1500, 3000, 5000, 8000, 12000, 17000};
    private static final String[] CODE_WORDS = {"ЛИСТОПАД", "МАЯК", "ЯНТАРЬ", "КОМПАС", "ОБСИДИАН", "ПРИЛИВ", "ЗИМОВЬЕ", "ГРАНИТ", "РОССЫПЬ", "ФАРВАТЕР", "КВАРЦ", "ТУМАН"};
    public static int quotaFor(int expedition) {
        if (expedition <= 0) return QUOTA_TABLE[0];
        return expedition <= QUOTA_TABLE.length ? QUOTA_TABLE[expedition - 1] : QUOTA_TABLE[QUOTA_TABLE.length - 1] + 3000 * (expedition - QUOTA_TABLE.length);
    }
    public String getCodeWord() { return codeWord; }
    public int upgradeLevel(String id) { return upgrades.getOrDefault(id, 0); }
    public void setUpgradeLevel(String id, int level) { upgrades.put(id, level); markDirty(); }
    public void bumpStat(java.util.UUID id, String name, int idx) {
        stats.computeIfAbsent(id.toString(), k -> new int[3])[idx]++;
        statNames.put(id.toString(), name);
        markDirty();
    }
    public java.util.List<String> statLines() {
        java.util.List<String> out = new java.util.ArrayList<>();
        stats.forEach((k, v) -> out.add(statNames.getOrDefault(k, k) + ": ранен " + v[0] + ", спас " + v[1] + ", погиб " + v[2]));
        return out;
    }
    public boolean isStudied(String id) { return studied.contains(id); }
    public boolean markStudied(String id) { boolean n = studied.add(id); if (n) markDirty(); return n; }
    public int studiedCount() { return (int) studied.stream().filter(x -> !x.equals("unknown")).count(); }
    public void setResearchRequest(String id) { researchRequest = id; markDirty(); }
    /** Story stage of the base: grows with finished expeditions. */
    public int baseStage() { return Math.min(5, Math.max(1, expeditionNumber - (phase.isActive() ? 1 : 0))); }
    public boolean isDeliveryPending() { return deliveryPending; }
    public boolean isHubBuilt() { return hubBuilt; }
    public void markHubBuilt() { hubBuilt = true; markDirty(); }
    public void resetLoot() { lootCrates.clear(); lootedCrates.clear(); securedDoors.clear(); markDirty(); }
    /** The team is back at the base with its cargo; payout happens when the samples are handed in. */
    public void toPendingDelivery() {
        if (phase != ExpeditionPhase.EXTRACTION && phase != ExpeditionPhase.EXPLORATION) return;
        phase = ExpeditionPhase.RESULTS; extractionTicks = 0; deliveryPending = true; quotaMet = false; lastPayout = 0; markDirty();
    }
    public void settleDelivery() {
        if (!deliveryPending) return;
        deliveryPending = false;
        phase = ExpeditionPhase.EXTRACTION;
        completeExtraction();
    }
    public boolean hasContract() { return !contractSample.isEmpty(); }
    public boolean isContractForced() { return contractForced; }
    public String getContractSample() { return contractSample; }
    public int getContractCount() { return contractCount; }
    public int getContractReward() { return contractReward; }
    public String getContractResult() { return contractResult; }
    public int contractProgress() { return samples.getOrDefault(contractSample, 0); }
    /** Part of the equipment is withheld after a missed quota (expensive items: suppression device, access cards). */
    public boolean isEquipmentRestricted() { return lastQuotaMissed; }
    public String contractLine() {
        if (!hasContract()) return "";
        SampleRegistry.SampleType t = SampleRegistry.get(contractSample);
        return (contractForced ? "ПРИНУДИТЕЛЬНЫЙ КОНТРАКТ: " : "КОНТРАКТ: ") + (t == null ? contractSample : t.displayName())
                + " " + Math.min(contractCount, contractProgress()) + "/" + contractCount + " (+$" + contractReward + ")";
    }
    private void rollContract() {
        String[] pool = {"tissue", "blood", "parasite", "organ"};
        int max = Math.min(pool.length, 1 + expeditionNumber);
        boolean research = !researchRequest.isEmpty() && SampleRegistry.get(researchRequest) != null;
        contractSample = research ? researchRequest : pool[(int) (Math.random() * max)];
        researchRequest = "";
        SampleRegistry.SampleType t = SampleRegistry.get(contractSample);
        contractCount = lastQuotaMissed ? 3 : 2;
        contractReward = (t == null ? 100 : t.value()) * contractCount / (research ? 1 : 2);
        contractForced = lastQuotaMissed;
    }
    public boolean wasLastQuotaMissed() { return lastQuotaMissed; }
    public void startEndingExtraction(int ticks) { if (phase == ExpeditionPhase.EXPLORATION) { phase = ExpeditionPhase.EXTRACTION; extractionTicks = ticks; markDirty(); } }
    public void raiseThreat(int amount) { threatLevel = Math.min(100, threatLevel + amount); markDirty(); }
    public boolean isBossDefeated() { return bossDefeated; }
    public void setBossDefeated(boolean value) { bossDefeated = value; markDirty(); }
    public String getEnding() { return ending; }
    public void setEnding(String id) { ending = id == null ? "" : id; markDirty(); }

    public void setFacilityProfile(FacilityProfile profile) {
        if (profile != null && profile.isAvailable() && facilityProfile != profile) {
            facilityProfile = profile;
            markDirty();
        }
    }
    public int getDoorAccessLevel(long pos) { return securedDoors.getOrDefault(pos, 0); }
    public Map<Long, Integer> getSecuredDoors() { return Map.copyOf(securedDoors); }

    public void setDoorAccessLevel(long pos, int level) {
        if (level <= 0) securedDoors.remove(pos);
        else securedDoors.put(pos, Math.min(3, level));
        markDirty();
    }

    public void setFacilityPowerOnline(boolean online) {
        if (facilityPowerOnline != online) {
            facilityPowerOnline = online;
            markDirty();
        }
    }

    public void setFacilityLockdown(boolean active) {
        if (facilityLockdown != active) {
            facilityLockdown = active;
            markDirty();
        }
    }
    public Map<String, Integer> getSamples() { return Map.copyOf(samples); }

    public void setDifficultyLevel(int level) {
        difficultyLevel = Math.max(1, Math.min(10, level));
        markDirty();
    }

    public void registerLootCrate(long pos) {
        lootCrates.add(pos);
        lootedCrates.remove(pos);
        markDirty();
    }

    public boolean unregisterLootCrate(long pos) {
        boolean changed = lootCrates.remove(pos);
        lootedCrates.remove(pos);
        if (changed) markDirty();
        return changed;
    }

    public boolean isLootCrate(long pos) { return lootCrates.contains(pos); }
    public boolean isLootedCrate(long pos) { return lootedCrates.contains(pos); }

    public void markLootedCrate(long pos) {
        if (lootCrates.contains(pos)) {
            lootedCrates.add(pos);
            markDirty();
        }
    }

    public void startExpedition() {
        phase = ExpeditionPhase.DEPLOYMENT;
        expeditionTicks = 0;
        extractionTicks = 0;
        threatLevel = 0;
        lastPayout = 0;
        quotaMet = false;
        facilityPowerOnline = true;
        facilityLockdown = false;
        cameraSystemOnline = true;
        activeMajorEvent = "";
        majorEventTicks = 0;
        genesisPurificationTicks = 0;
        samples.clear();
        expeditionNumber++;
        if (quotaAuto) quota = quotaFor(expeditionNumber);
        // A missed quota is punished: the next expedition starts with an elevated threat level.
        if (lastQuotaMissed) threatLevel = 15;
        contractResult = "";
        rollContract();
        bossDefeated = false;
        ending = "";
        codeWord = CODE_WORDS[(int) (Math.random() * CODE_WORDS.length)];
        markDirty();
    }

    public void beginExploration() {
        if (phase == ExpeditionPhase.DEPLOYMENT) {
            phase = ExpeditionPhase.EXPLORATION;
            markDirty();
        }
    }

    public void beginExtraction() {
        if (phase == ExpeditionPhase.EXPLORATION) {
            phase = ExpeditionPhase.EXTRACTION;
            extractionTicks = 200;
            markDirty();
        }
    }

    public boolean tickExpedition() {
        expeditionTicks++;
        if (genesisPurificationTicks > 0) {
            genesisPurificationTicks--;
            if (genesisPurificationTicks % 20 == 0 || genesisPurificationTicks == 0) markDirty();
        }
        if (phase == ExpeditionPhase.EXTRACTION && extractionTicks > 0) {
            extractionTicks--;
            if (extractionTicks == 0) return true;
        }
        if (phase == ExpeditionPhase.EXPLORATION && expeditionTicks % 1200 == 0 && threatLevel < 100) {
            threatLevel = Math.min(100, threatLevel + 5);
            markDirty();
        }
        if (expeditionTicks % 20 == 0) markDirty();
        return false;
    }

    public void completeExtraction() {
        if (phase != ExpeditionPhase.EXTRACTION) return;
        int value = getCargoValue();
        lastPayout = value;
        quotaMet = value >= quota;
        lastQuotaMissed = !quotaMet;
        teamMoney += value;
        if (quotaMet) teamMoney += Math.max(100, quota / 10);
        else {
            // Penalty for a missed quota.
            int fine = Math.min(teamMoney, Math.max(100, quota / 10));
            teamMoney -= fine;
            contractResult = "Квота не выполнена: штраф $" + fine + ".";
        }
        if (hasContract()) {
            if (contractProgress() >= contractCount) {
                teamMoney += contractReward;
                contractResult += " Контракт выполнен: +$" + contractReward + ".";
            } else if (contractForced) {
                int fine = Math.min(teamMoney, contractReward / 2);
                teamMoney -= fine;
                contractResult += " Принудительный контракт провален: штраф $" + fine + ".";
            } else contractResult += " Контракт не выполнен.";
        }
        samples.clear();
        phase = ExpeditionPhase.RESULTS;
        extractionTicks = 0;
        markDirty();
    }

    public void failExpedition() {
        if (phase != ExpeditionPhase.EXPLORATION && phase != ExpeditionPhase.EXTRACTION) return;
        phase = ExpeditionPhase.TEAM_WIPE;
        extractionTicks = 0;
        lastPayout = 0;
        quotaMet = false;
        samples.clear();
        markDirty();
    }

    public void resetExpedition() {
        phase = ExpeditionPhase.IDLE;
        expeditionTicks = 0;
        extractionTicks = 0;
        threatLevel = 0;
        facilityLockdown = false;
        lastPayout = 0;
        quotaMet = false;
        samples.clear();
        markDirty();
    }

    public void addMoney(int amount) {
        teamMoney = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, (long) teamMoney + amount));
        markDirty();
    }

    public void setMoney(int amount) {
        teamMoney = Math.max(0, amount);
        markDirty();
    }

    public void setQuota(int amount) {
        quotaAuto = false;
        quota = Math.max(0, amount);
        markDirty();
    }

    public boolean addSample(String id, int count) {
        if (SampleRegistry.get(id) == null || count <= 0) return false;
        samples.merge(id.toLowerCase(), count, Integer::sum);
        markDirty();
        return true;
    }

    public int collectPlayerInventories(MinecraftServer server) {
        int collected = 0;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            PlayerInventory inventory = player.getInventory();
            for (int slot = 0; slot < inventory.size(); slot++) {
                ItemStack stack = inventory.getStack(slot);
                String id = ModItems.getSampleId(stack.getItem());
                if (id == null || stack.isEmpty()) continue;
                int count = stack.getCount();
                samples.merge(id, count, Integer::sum);
                collected += count;
                inventory.setStack(slot, ItemStack.EMPTY);
            }
            player.currentScreenHandler.sendContentUpdates();
        }
        if (collected > 0) markDirty();
        return collected;
    }

    public int sellSamples() {
        int total = getCargoValue();
        if (total > 0) {
            teamMoney = (int) Math.min(Integer.MAX_VALUE, (long) teamMoney + total);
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
        String suffix = phase == ExpeditionPhase.EXTRACTION
                ? " §8| §eЭВАКУАЦИЯ " + (extractionTicks / 20) + "с" : "";
        return "§c[CONTAINMENT] §f" + phase.id().toUpperCase()
                + " §8| §6$" + teamMoney + " §8| §eКВОТА $" + quota
                + " §8| §6ГРУЗ $" + getCargoValue()
                + " §8| §dОБЪЕКТ " + facilityProfile.displayName()
                + " §8| §4УГРОЗА " + threatLevel + "%"
                + " §8| " + (facilityPowerOnline ? "§aПИТАНИЕ ON" : "§4ПИТАНИЕ OFF")
                + " §8| " + (facilityLockdown ? "§4БЛОКИРОВКА ON" : "§7БЛОКИРОВКА OFF")
                + (hasContract() ? " §8| §6" + contractLine() : "")
                + (activeMajorEvent.isEmpty() ? "" : " §8| §cСОБЫТИЕ " + activeMajorEvent.toUpperCase()) + suffix;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        nbt.putString("Phase", phase.id());
        nbt.putInt("TeamMoney", teamMoney);
        nbt.putInt("Quota", quota);
        nbt.putInt("ExpeditionTicks", expeditionTicks);
        nbt.putInt("ExpeditionNumber", expeditionNumber);
        nbt.putInt("ThreatLevel", threatLevel);
        nbt.putInt("ExtractionTicks", extractionTicks);
        nbt.putInt("LastPayout", lastPayout);
        nbt.putBoolean("QuotaMet", quotaMet);
        nbt.putInt("DifficultyLevel", difficultyLevel);
        nbt.putBoolean("FacilityPowerOnline", facilityPowerOnline);
        nbt.putBoolean("FacilityLockdown", facilityLockdown);
        nbt.putBoolean("CameraSystemOnline", cameraSystemOnline);
        nbt.putString("ActiveMajorEvent", activeMajorEvent);
        nbt.putInt("MajorEventTicks", majorEventTicks);
        nbt.putInt("GenesisPurificationTicks", genesisPurificationTicks);
        nbt.putString("FacilityProfile", facilityProfile.id());
        nbt.putBoolean("BossDefeated", bossDefeated);
        nbt.putString("Ending", ending);
        nbt.putBoolean("QuotaAuto", quotaAuto);
        nbt.putBoolean("LastQuotaMissed", lastQuotaMissed);
        nbt.putString("CodeWord", codeWord);
        NbtCompound upNbt = new NbtCompound();
        upgrades.forEach(upNbt::putInt);
        nbt.put("Upgrades", upNbt);
        NbtCompound stNbt = new NbtCompound();
        stats.forEach((k, v) -> { stNbt.putIntArray(k, v); stNbt.putString("n_" + k, statNames.getOrDefault(k, k)); });
        nbt.put("Stats", stNbt);
        nbt.putBoolean("DeliveryPending", deliveryPending);
        nbt.putBoolean("HubBuilt", hubBuilt);
        nbt.putString("ResearchRequest", researchRequest);
        net.minecraft.nbt.NbtList studiedList = new net.minecraft.nbt.NbtList();
        for (String x : studied) studiedList.add(net.minecraft.nbt.NbtString.of(x));
        nbt.put("Studied", studiedList);
        nbt.putString("ContractSample", contractSample);
        nbt.putInt("ContractCount", contractCount);
        nbt.putInt("ContractReward", contractReward);
        nbt.putBoolean("ContractForced", contractForced);
        nbt.putString("ContractResult", contractResult);
        nbt.putLongArray("LootCrates", lootCrates.stream().mapToLong(Long::longValue).toArray());
        nbt.putLongArray("LootedCrates", lootedCrates.stream().mapToLong(Long::longValue).toArray());
        NbtCompound doorsNbt = new NbtCompound();
        securedDoors.forEach((pos, level) -> doorsNbt.putInt(Long.toString(pos), level));
        nbt.put("SecuredDoors", doorsNbt);
        NbtCompound sampleNbt = new NbtCompound();
        samples.forEach(sampleNbt::putInt);
        nbt.put("Samples", sampleNbt);
        return nbt;
    }

    public static ProtocolState fromNbt(NbtCompound nbt) {
        ProtocolState state = new ProtocolState();
        state.phase = ExpeditionPhase.byId(nbt.getString("Phase"));
        if (nbt.contains("TeamMoney")) state.teamMoney = nbt.getInt("TeamMoney");
        if (nbt.contains("Quota")) state.quota = nbt.getInt("Quota");
        state.expeditionTicks = nbt.getInt("ExpeditionTicks");
        state.expeditionNumber = nbt.getInt("ExpeditionNumber");
        state.threatLevel = nbt.getInt("ThreatLevel");
        state.extractionTicks = nbt.getInt("ExtractionTicks");
        state.lastPayout = nbt.getInt("LastPayout");
        state.quotaMet = nbt.getBoolean("QuotaMet");
        if (nbt.contains("DifficultyLevel")) state.difficultyLevel = Math.max(1, Math.min(10, nbt.getInt("DifficultyLevel")));
        if (nbt.contains("FacilityPowerOnline")) state.facilityPowerOnline = nbt.getBoolean("FacilityPowerOnline");
        if (nbt.contains("FacilityLockdown")) state.facilityLockdown = nbt.getBoolean("FacilityLockdown");
        if (nbt.contains("CameraSystemOnline")) state.cameraSystemOnline = nbt.getBoolean("CameraSystemOnline");
        if (nbt.contains("ActiveMajorEvent")) state.activeMajorEvent = nbt.getString("ActiveMajorEvent");
        if (nbt.contains("MajorEventTicks")) state.majorEventTicks = Math.max(0, nbt.getInt("MajorEventTicks"));
        if (nbt.contains("GenesisPurificationTicks")) state.genesisPurificationTicks = Math.max(0, nbt.getInt("GenesisPurificationTicks"));
        state.bossDefeated = nbt.getBoolean("BossDefeated");
        state.ending = nbt.getString("Ending");
        state.quotaAuto = !nbt.contains("QuotaAuto") || nbt.getBoolean("QuotaAuto");
        state.lastQuotaMissed = nbt.getBoolean("LastQuotaMissed");
        state.codeWord = nbt.getString("CodeWord");
        NbtCompound upN = nbt.getCompound("Upgrades");
        for (String k : upN.getKeys()) state.upgrades.put(k, upN.getInt(k));
        NbtCompound stN = nbt.getCompound("Stats");
        for (String k : stN.getKeys()) {
            if (k.startsWith("n_")) continue;
            int[] v = stN.getIntArray(k);
            if (v.length == 3) { state.stats.put(k, v); state.statNames.put(k, stN.getString("n_" + k)); }
        }
        state.deliveryPending = nbt.getBoolean("DeliveryPending");
        state.hubBuilt = nbt.getBoolean("HubBuilt");
        state.researchRequest = nbt.getString("ResearchRequest");
        net.minecraft.nbt.NbtList sl = nbt.getList("Studied", 8);
        for (int i = 0; i < sl.size(); i++) state.studied.add(sl.getString(i));
        state.contractSample = nbt.getString("ContractSample");
        state.contractCount = nbt.getInt("ContractCount");
        state.contractReward = nbt.getInt("ContractReward");
        state.contractForced = nbt.getBoolean("ContractForced");
        state.contractResult = nbt.getString("ContractResult");
        if (nbt.contains("FacilityProfile")) {
            FacilityProfile savedProfile = FacilityProfile.byId(nbt.getString("FacilityProfile"));
            state.facilityProfile = savedProfile == null || !savedProfile.isAvailable() ? FacilityProfile.BIOS : savedProfile;
        }
        for (long pos : nbt.getLongArray("LootCrates")) state.lootCrates.add(pos);
        for (long pos : nbt.getLongArray("LootedCrates")) state.lootedCrates.add(pos);
        NbtCompound doorsNbt = nbt.getCompound("SecuredDoors");
        for (String key : doorsNbt.getKeys()) {
            try { state.securedDoors.put(Long.parseLong(key), Math.max(1, Math.min(3, doorsNbt.getInt(key)))); }
            catch (NumberFormatException ignored) { }
        }
        NbtCompound sampleNbt = nbt.getCompound("Samples");
        for (String key : sampleNbt.getKeys()) state.samples.put(key, sampleNbt.getInt(key));
        return state;
    }
}