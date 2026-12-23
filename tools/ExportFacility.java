import ru.containmentprotocol.facility.*;
import ru.containmentprotocol.expedition.FacilityProfile;

/** Export actual occupied cells for review without initializing Minecraft. */
public class ExportFacility {
    public static void main(String[] args) {
        var plan=FacilityPlan.make(Long.parseLong(args[1]),FacilityProfile.valueOf(args[0]),true);
        var b=new Building(plan,Building.Quality.HIGH,true);
        System.out.println(plan.profile()+" "+plan.layout()+" "+plan.seed());
        for(var room:plan.rooms())
            System.out.printf("room %s %s %d %d %d %d %d %d %s%n",room.label(),room.suite(),room.x(),room.y(),
                    room.z(),room.w(),room.d(),room.height(),room.state());
        b.tiles.forEach((p,t)->System.out.println(p.x()+" "+p.y()+" "+p.z()+" "+t.name()+" "+t.turn()));
    }
}
