package ru.containmentprotocol.facility;

import java.util.*;
import ru.containmentprotocol.expedition.FacilityProfile;
import static ru.containmentprotocol.facility.Assembly.*;

public enum Suite {
    ARRIVAL("ADM",6,RECEPTION,WAITING,SECURITY,OFFICE),
    RECORDS("ADM",4,ARCHIVE,ARCHIVE,OFFICE,COPIER),
    BRIEFING("ADM",5,MEETING,MEETING,CONTROL,COFFEE),
    RESEARCH_OFFICE("ADM",4,OFFICE,MICROSCOPY,ARCHIVE,OFFICE),
    LOCKER_ROOM("ADM",4,LOCKERS,WAITING,LOCKERS,LAUNDRY),
    CAFETERIA("ADM",5,COFFEE,DINING,DINING,KITCHEN),
    CHECKPOINT("ADM",4,SECURITY,LOCKERS,CONTROL,WAITING),
    PRINT_ROOM("ADM",4,COPIER,ARCHIVE,COPIER,PACKING),
    ANALYSIS("LAB",6,MICROSCOPY,ASSAY,STORAGE,MICROSCOPY),
    CRYO_STORE("LAB",7,CRYO,CRYO,CONTROL,STORAGE),
    OPTICS("LAB",5,MICROSCOPY,MICROSCOPY,OFFICE,OPTICAL),
    INCUBATOR("LAB",7,POD,ASSAY,POD,MONITORING),
    WASHROOM("LAB",5,WASH,WASH,STORAGE,LAUNDRY),
    SAMPLE_BANK("LAB",5,STORAGE,ASSAY,CRYO,STORAGE),
    OBSERVATORY("LAB",6,OPTICAL,MONITORING,CONTROL,OPTICAL),
    SPECTROMETRY("LAB",5,ASSAY,OPTICAL,ASSAY,OFFICE),
    NEUROLOGY("MED",5,DIAGNOSTIC,MONITORING,MICROSCOPY,BEDSIDE),
    SURGERY("MED",6,THEATRE,STERILE,MONITORING,WASH),
    WARD("MED",5,BEDSIDE,BEDSIDE,NURSING,BEDSIDE),
    MORGUE("MED",5,CRYO,THEATRE,CRYO,WASH),
    ISOLATION("MED",5,BEDSIDE,STERILE,WASH,MONITORING),
    PHARMACY("MED",4,STERILE,STORAGE,NURSING,RECEPTION),
    TRIAGE("MED",5,NURSING,WAITING,DIAGNOSTIC,RECEPTION),
    RADIOLOGY("MED",6,DIAGNOSTIC,CONTROL,DIAGNOSTIC,STERILE),
    POWER("TEC",8,DYNAMO,SWITCHBOARD,DYNAMO,REPAIR),
    SERVERS("TEC",6,RACK,RACK,CONTROL,RACK),
    PUMP_HALL("TEC",7,PUMP,PUMP,SWITCHBOARD,REPAIR),
    VENTILATION("TEC",6,AIR,AIR,PUMP,SWITCHBOARD),
    SUBSTATION("TEC",6,SWITCHBOARD,SWITCHBOARD,DYNAMO,CONTROL),
    WORKSHOP("TEC",5,REPAIR,REPAIR,PACKING,STORAGE),
    COOLING("TEC",7,CHILLER,PUMP,AIR,CHILLER),
    DISPATCH("TEC",5,CONTROL,CONTROL,MONITORING,RACK),
    HOLDING("BIO",7,POD,SECURITY,MONITORING,STERILE),
    NEST("BIO",8,BREACH,POD,BREACH,CRYO),
    ORIGIN("BIO",9,BREACH,CONTROL,POD,ASSAY),
    QUARANTINE("BIO",6,STERILE,SECURITY,WASH,LOCKERS),
    TRANSFER("LOG",5,PACKING,STORAGE,SECURITY,TRANSPORT),
    LOADING("LOG",7,TRANSPORT,TRANSPORT,REPAIR,PACKING),
    COLD_CHAIN("LOG",6,CHILLER,CRYO,TRANSPORT,PACKING),
    SORTING("LOG",5,PACKING,PACKING,COPIER,STORAGE),
    LINEN("LOG",4,LAUNDRY,LAUNDRY,TRANSPORT,LOCKERS);

    public final String zone;
    final int height;
    final List<Assembly> groups;
    Suite(String zone, int height, Assembly... groups) {
        this.zone=zone;
        this.height=height;
        this.groups=List.of(groups);
    }

    static Suite choose(FacilityProfile p,int id,int column, Set<Suite> used,Random rng) {
        if(id==0) return ARRIVAL;
        if(id==1) return ANALYSIS;
        if(id==2) return POWER;
        if(id==3) return switch(p) {
            case BIOS -> SAMPLE_BANK;
            case GENESIS -> INCUBATOR;
            case MEDEA -> WARD;
            case ZERO -> ORIGIN;
        };
        String focus=switch(p) {
            case BIOS -> "LAB";
            case GENESIS -> "BIO";
            case MEDEA -> "MED";
            case ZERO -> "TEC";
        };
        String zone=switch(Math.floorMod(column,4)) {
            case 0 -> "ADM";
            case 1 -> "LAB";
            case 2 -> "LOG";
            default -> focus;
        };
        int total=0;
        Suite selected=null;
        for(Suite s:values()) if(!used.contains(s) && (s!=ORIGIN || p==FacilityProfile.ZERO)
                && (s!=NEST || p==FacilityProfile.GENESIS || p==FacilityProfile.ZERO)) {
            int weight=1+(s.zone.equals(focus)?6:0)+(s.zone.equals(zone)?4:0);
            total+=weight;
            if(rng.nextInt(total)<weight) selected=s;
        }
        return Objects.requireNonNull(selected);
    }
}
