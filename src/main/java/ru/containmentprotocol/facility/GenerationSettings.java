package ru.containmentprotocol.facility;

import com.google.gson.*;
import java.nio.file.*;
import java.io.IOException;
import net.fabricmc.loader.api.FabricLoader;
import ru.containmentprotocol.ContainmentProtocol;

public final class GenerationSettings {
    public boolean generatedRaids=true;
    public Building.Quality generationQuality=Building.Quality.HIGH;
    public boolean enableVerticalGeneration=true;
    public boolean enableSmallProps=true;
    public boolean environmentalSounds=true;
    public int blocksPerTick=1024;

    static GenerationSettings load() {
        var path=FabricLoader.getInstance().getConfigDir().resolve("containment-facilities.json");
        Gson gson=new GsonBuilder().setPrettyPrinting().create();
        try {
            if(Files.notExists(path)) Files.writeString(path,gson.toJson(new GenerationSettings()));
            var cfg=gson.fromJson(Files.readString(path),GenerationSettings.class);
            if(cfg!=null && cfg.generationQuality!=null) {
                cfg.blocksPerTick=Math.max(128,Math.min(4096,cfg.blocksPerTick));
                return cfg;
            }
        } catch(IOException | JsonParseException e) {
            ContainmentProtocol.LOGGER.warn("Invalid facility settings",e);
        }
        return new GenerationSettings();
    }
}
