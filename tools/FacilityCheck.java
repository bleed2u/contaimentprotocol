import ru.containmentprotocol.facility.*;
import ru.containmentprotocol.expedition.FacilityProfile;
import java.util.*;

public class FacilityCheck {
    public static void main(String[] args) {
        var suites=EnumSet.noneOf(Suite.class);
        var scenes=EnumSet.noneOf(Assembly.class);
        var groups=EnumSet.noneOf(Assembly.class);
        var layouts=EnumSet.noneOf(FacilityPlan.Layout.class);
        var patterns=new HashSet<String>();
        var models=new TreeSet<String>();
        long time=0,blocks=0,rooms=0;
        for(var profile:FacilityProfile.values()) for(int i=0;i<100;i++) {
            var q=Building.Quality.values()[i%4];
            var start=System.nanoTime();
            var plan=FacilityPlan.make(i,profile,true);
            var a=new Building(plan,q,true);
            time+=System.nanoTime()-start;
            var other=FacilityPlan.make(i,profile,true);
            if(!other.equals(plan)||!a.tiles.equals(new Building(other,q,true).tiles)) throw new AssertionError("seed "+i);
            if(a.targets.stream().filter(p->a.tiles.get(p).name().equals("@crate")).count()<4)
                throw new AssertionError("Insufficient free caches");
            for(var link:plan.links()) {
                var from=link.a();
                var to=link.b();
                int dx=Integer.signum(to.x()-from.x()),dz=Integer.signum(to.z()-from.z());
                for(int t=0;t<=26;t++) {
                    int h=from.y()+Integer.signum(to.y()-from.y())*Math.max(0,Math.min(6,t-10));
                    for(int lateral=-1;lateral<=1;lateral++) for(int y=0;y<=3;y++) {
                        var p=new Building.Point(from.x()+dx*t-dz*lateral,h+y,from.z()+dz*t+dx*lateral);
                        if((y==0)!=a.tiles.containsKey(p)) throw new AssertionError("Route "+p+" "+a.tiles.get(p)+" link="+link+" t="+t+" profile="+profile+" seed="+i);
                    }
                }
            }
            if(i%10==0) {
                var flat=FacilityPlan.make(i,profile,false);
                if(flat.rooms().stream().anyMatch(r->r.y()!=0)) throw new AssertionError("Vertical switch");
                if(!a.targets.equals(new Building(plan,Building.Quality.LOW,false).targets))
                    throw new AssertionError("Quality moved objective");
            }
            a.tiles.values().forEach(t->models.add(t.name()));
            plan.rooms().forEach(r->{
                suites.add(r.suite());
                patterns.add(r.suite()+"-"+r.pattern());
            });
            layouts.add(plan.layout());
            groups.addAll(a.placed);
            scenes.addAll(a.scenes);
            blocks+=a.tiles.size();
            rooms+=plan.rooms().size();
        }
        System.out.printf("400 plans + repeats, %.2f ms/plan, %d blocks, %d rooms, %d layouts, %d suites, %d assemblies, %d scenes%n",
                time/4e8,blocks,rooms,layouts.size(),suites.size(),groups.size(),scenes.size());
        System.out.println(models);
        System.out.println(scenes);
        System.out.println(patterns.size()+" suite/pattern pairs");
        if(suites.size()!=Suite.values().length || layouts.size()!=7 || groups.size()!=Assembly.values().length ||
                scenes.size()!=15) throw new AssertionError("Coverage");
    }
}
