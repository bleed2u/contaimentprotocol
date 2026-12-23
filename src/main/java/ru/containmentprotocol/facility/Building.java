package ru.containmentprotocol.facility;

import java.util.*;
import static ru.containmentprotocol.facility.FacilityPlan.*;
import static ru.containmentprotocol.facility.Assembly.*;
import ru.containmentprotocol.expedition.FacilityProfile;

/** Integer occupancy is conservative: even a partial model consumes its entire cell. */
public final class Building {
    public enum Quality { LOW, MEDIUM, HIGH, ULTRA }
    public record Point(int x,int y,int z) {
        Point plus(int a,int h,int b) {return new Point(x+a,y+h,z+b);}
    }
    public record Tile(String name,int turn) {}
    public final FacilityPlan plan;
    public final Map<Point,Tile> tiles=new LinkedHashMap<>();
    final Set<Point> floors=new HashSet<>();
    public final Map<Point,Room> signs=new LinkedHashMap<>();
    public final Set<Point> targets=new LinkedHashSet<>();
    public final Set<Assembly> scenes=EnumSet.noneOf(Assembly.class);
    public final Map<Integer,List<Assembly>> contents=new TreeMap<>();
    public final List<Assembly> placed=new ArrayList<>();
    private final Quality quality;
    private final boolean extras;
    private static final int[] DX={0,-1,0,1}, DZ={1,0,-1,0};

    public Building(FacilityPlan plan,Quality quality,boolean extras) {
        this.plan=plan;
        this.quality=quality;
        this.extras=extras;
        for(Room r:plan.rooms()) shell(r);
        for(Link link:plan.links()) passage(link.a(),link.b());
        // Reserve at least four ordinary sample caches, even in workshop-heavy wings.
        int count=0;
        for(Room r:plan.rooms()) {
            if(r.id()>0 && !r.suite().zone.equals("ADM") && !r.suite().zone.equals("TEC")) {
                goal(center(r).plus(-2,1,-2),"@crate");
                count++;
            }
        }
        for(Room r:plan.rooms()) {
            if(count>=4) break;
            if(r.id()==0) continue;
            Point point=center(r).plus(-2,1,-2);
            if(!tiles.containsKey(point)) { goal(point,"@crate");count++; }
        }
        for(Room r:plan.rooms()) interior(r);
        validate();
    }

    private void put(Point p,String name,int turn) {
        if(tiles.putIfAbsent(p,new Tile(name,turn&3))!=null)
            throw new IllegalStateException("Overlap "+p+" "+name+" "+tiles.get(p));
    }
    private void goal(Point p,String name) {
        put(p,name,0);
        targets.add(p);
    }
    private static Point center(Room r) {return new Point(r.x(),r.y(),r.z());}
    private String finish(Room r) {
        String zone=r.suite().zone.toLowerCase(Locale.ROOT);
        if(r.state()==State.INFESTED) return "bio";
        if(plan.profile()==FacilityProfile.ZERO && zone.equals("adm")) return "tec";
        return zone;
    }
    private void shell(Room r) {
        String m=finish(r);
        boolean broken=r.state()==State.DAMAGED || r.state()==State.SHATTERED;
        for(int x=-r.w();x<=r.w();x++) for(int z=-r.d();z<=r.d();z++) {
            if(!r.contains(x,z)) continue;
            Point p=center(r).plus(x,0,z);
            boolean edge=false;
            for(int i=0;i<4;i++) if(!r.contains(x+DX[i],z+DZ[i])) edge=true;
            String floor=x==0 || z==0 ? "_track" : Math.abs(x)==2 && Math.abs(z)==2?"_hazard":"_tile";
            put(p,m+floor,0);
            if(edge) {
                for(int y=1;y<=r.height();y++) {
                    String wall=y==1?"_base":y==3?"_stripe":"_wall";
                    if(broken && x>0 && z>=1 && y<=3) wall="_crack";
                    put(p.plus(0,y,0),m+wall,0);
                }
            } else {
                floors.add(p);
                if(Math.abs(x)==3 && Math.abs(z)==1) {
                    String fixture=switch(m) {
                        case "med" -> r.suite()==Suite.SURGERY?"surgical":"cold";
                        case "tec" -> "cage";
                        case "lab" -> "twin";
                        case "bio" -> "signal";
                        case "log" -> "pendant";
                        default -> "grid";
                    };
                    if(r.state()==State.POWERLESS || broken && x>0) fixture=z>0?"reserve":"failed";
                    put(p.plus(0,r.height(),0),fixture,0);
                }
                if(Math.abs(x)==1 && z==0)
                    put(p.plus(0,r.height(),0),x>0?"@camera":"@alarm",0);
                if(x==2 && r.height()>=5)
                    put(p.plus(0,r.height(),0),switch(m) {
                        case "tec" -> z%3==0?"trunk_joint":"cable";
                        case "med" -> z%4==0?"duct_intake":"duct_run";
                        default -> r.state()==State.INFESTED?"bio_pipe":
                                z%4==0?"hanger":z%3==0?"pipe_joint":"pipe";
                    },0);
                if(x==-2 && z==0 && r.height()>=5)
                    put(p.plus(0,r.height(),0),broken?"wire_drop":m.equals("tec")?"hatch":"fan_grate",0);
            }
            put(p.plus(0,r.height()+1,0),m+(x==2?"_vent":"_roof"),0);
        }
        if(r.height()==10 && r.id()==0) balcony(r);
    }
    private void balcony(Room r) {
        // A traversable gallery along the south wall, with stairs from both ends.
        for(int z=5;z<=6;z++) for(int x=-7;x<=7;x++) {
            int h=Math.min(5,8-Math.abs(x));
            Point p=center(r).plus(x,h,z);
            put(p,h==5?"adm_tile":"@step",x<0?3:1);
            if(h==5 && z==5) put(p.plus(0,1,0),"@rail",0);
        }
    }
    private void passage(Room a,Room b) {
        int dx=Integer.signum(b.x()-a.x()),dz=Integer.signum(b.z()-a.z());
        int start=dx==0?a.d():a.w(),end=26-(dx==0?b.d():b.w());
        boolean slope=a.y()!=b.y();
        int radius=!slope && (a.id()+b.id())%3==0?3:2;
        int rise=Integer.signum(b.y()-a.y());
        String m=finish(b);
        for(int t=start;t<=end;t++) {
            boolean door=t==start || t==end;
            int offset=Math.max(0,Math.min(6,t-10));
            int y=a.y()+rise*offset;
            boolean step=slope && t>= (rise>0?11:10) && t<=(rise>0?16:15);
            int width=door?2:radius;
            for(int s=-width;s<=width;s++) {
                Point p=new Point(a.x()+t*dx-s*dz,y,a.z()+t*dz+s*dx);
                if(door) {
                    for(int h=1;h<=4;h++) {
                        Point q=p.plus(0,h,0);
                        tiles.remove(q);
                        if(Math.abs(s)==2 || h==4) put(q,m+"_frame",0);
                    }
                    if(Math.abs(s)<2) floors.add(p);
                    continue;
                }
                int turn=dx==0?(dz>0?0:2):(dx>0?3:1);
                put(p,step?"@step":m+(s==0?"_track":"_tile"),step && rise<0?turn+2:turn);
                if(Math.abs(s)==width) {
                    // Recessed access locker on a side wall, never on the route.
                    boolean vault=!slope && s>0 && t==13 && (a.id()+b.id())%2==0;
                    if(vault) {
                        int level=1+b.id()%3;
                        put(p.plus(0,1,0),"@door"+level,turn+1);
                        put(p.plus(0,2,0),"@top"+level,turn+1);
                        put(p.plus(0,3,0),m+"_frame",0);
                        put(p.plus(0,4,0),m+"_frame",0);
                        Point niche=p.plus(-dz,0,dx);
                        put(niche,m+"_tile",0);
                        put(niche.plus(0,1,0),"@bonus",0);
                        put(niche.plus(0,2,0),m+"_base",0);
                        for(int i=-1;i<=1;i++) {
                            Point wall=niche.plus(i==0?-dz:i*dx,0,i==0?dx:i*dz);
                            for(int h=1;h<=2;h++) if(!tiles.containsKey(wall.plus(0,h,0)))
                                put(wall.plus(0,h,0),m+"_wall",0);
                        }
                        continue;
                    }
                    for(int h=1;h<=4;h++) {
                        boolean glass=!slope && s<0 && t>=12 && t<=14 && (h==2 || h==3);
                        if(glass) {
                            Point bay=p.plus(dz,0,-dx);
                            put(bay.plus(0,h,0),h==2?"rack":"panel",turn+1);
                            put(bay.plus(dz,h,-dx),m+"_base",0);
                            if(h==2) {
                                put(bay.plus(0,1,0),m+"_tile",0);
                                put(bay.plus(0,4,0),m+"_roof",0);
                                if(t!=13) for(int l=2;l<=3;l++)
                                    put(bay.plus((t-13)*dx,l,(t-13)*dz),m+"_wall",0);
                            }
                        }
                        put(p.plus(0,h,0),glass?"window":m+(h==3?"_stripe":h==1?"_base":"_wall"),turn+1);
                    }
                } else {
                    floors.add(p);
                    if(s==0 && (t==start+1 || t==end-1)) {
                        Point sign=p.plus(0,4,0);
                        put(sign,"@sign",t==start+1?turn:turn+2);
                        signs.put(sign,t==start+1?a:b);
                    } else if(s==0 && t%5==2 && !slope) put(p.plus(0,4,0),"strip",turn);
                    if(s==-1 && !slope) put(p.plus(0,4,0),t%4==0?"strap":"cable",turn);
                    if(slope && s==0 && t%4==0 && t!=start+1 && t!=end-1) put(p.plus(0,4,0),"reserve",turn);
                }
                put(p.plus(0,5,0),m+"_roof",0);
            }
        }
    }

    private Assembly scene(Room r,Random rng) {
        if(r.id()<2 || rng.nextInt(100)>=32) return null;
        List<Assembly> choices=switch(r.state()) {
            case INFESTED,SHATTERED -> List.of(BREACH,THAW,BARRICADE);
            case LEAK -> List.of(LEAK,SPILL);
            case POWERLESS -> List.of(BLACKOUT,Assembly.ABANDONED);
            case EVACUATED -> List.of(FLIGHT,LOST_MAIL,RELIEF);
            default -> switch(r.suite().zone) {
                case "ADM" -> List.of(OVERTIME,LOST_MAIL,WATCH);
                case "MED" -> List.of(ABORTED,RESCUE);
                case "TEC" -> List.of(SALVAGE,BLACKOUT);
                case "LAB" -> List.of(SPILL,THAW,OVERTIME);
                default -> List.of(WATCH,BARRICADE,RELIEF);
            };
        };
        Assembly a=choices.get(rng.nextInt(choices.size()));
        return scenes.contains(a)?null:a;
    }

    private void interior(Room r) {
        Point origin=center(r);
        if(r.id()==0) {
            goal(origin.plus(-2,1,-2),"@terminal");
            put(origin.plus(-2,2,-2),"@upper",0);
            goal(origin.plus(2,1,-2),"@power");
            if(plan.profile()==FacilityProfile.GENESIS) goal(origin.plus(-2,1,2),"@purge");
        } else if(r.suite()==Suite.POWER) goal(origin.plus(2,1,2),"@power");

        if(r.state()==State.INFESTED) {
            for(int i=2;i<=4;i++) {
                Point p=origin.plus(i,1,-2);
                if(floors.contains(p.plus(0,-1,0))) put(p,i==2?"@node":"@growth",0);
            }
        }
        Random rng=stream(plan.seed(),r.id(),6);
        Assembly event=scene(r,stream(plan.seed(),r.id(),7));
        int count=Math.min(4,2+quality.ordinal());
        List<Assembly> installed=new ArrayList<>();
        for(int quadrant=0;quadrant<count;quadrant++) {
            int q=(quadrant+r.id())%4;
            Assembly a=quadrant==1 && event!=null?event:r.suite().groups.get(quadrant);
            for(int attempt=0;attempt<4;attempt++) {
                if(!install(r,a,(q+attempt)%4,rng,false)) continue;
                installed.add(a);
                placed.add(a);
                if(a==event) scenes.add(a);
                break;
            }
        }
        if(installed.isEmpty() || installed.get(0)!=r.suite().groups.get(0))
            throw new IllegalStateException("Missing primary equipment "+r);
        contents.put(r.id(),List.copyOf(installed));
        if(quality.ordinal()>=2) {
            // A second bank of workstations, set back from the perimeter to leave an aisle.
            int budget=quality==Quality.ULTRA?4:2;
            for(int q=0;q<4 && budget>0;q++) {
                Assembly extra=r.suite().groups.get((q+2)%4);
                if(install(r,extra,q,rng,true)) {placed.add(extra);budget--;}
            }
        }
        dress(r);
    }

    private void dress(Room r) {
        Point o=center(r);
        String finish=finish(r);
        boolean clinical=finish.equals("lab") || finish.equals("med") || finish.equals("bio");
        // Short framed observation partitions at the edge of equipment bays.
        if(clinical && r.height()>=5 && r.pattern()!=1) {
            for(int side:new int[]{-1,1}) {
                int z=side*(r.d()-3);
                for(int x=3;x<=r.w()-2;x++) {
                    Point foot=o.plus(side*x,0,z);
                    if(!clear(foot) || tiles.containsKey(foot.plus(0,4,0))) continue;
                    put(foot.plus(0,1,0),finish+"_base",0);
                    put(foot.plus(0,2,0),"window",0);
                    put(foot.plus(0,3,0),"window",0);
                    put(foot.plus(0,4,0),finish+"_frame",0);
                }
            }
        }
        for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) {
            // Anchor a vertical service column to the corner of large empty bays.
            int x=sx*(r.w()-2),z=sz*(r.d()-2);
            Point foot=o.plus(x,0,z);
            if(clear(foot) && r.height()>=6 && !tiles.containsKey(foot.plus(0,4,0))) {
                for(int y=1;y<=r.height();y++)
                    if(!tiles.containsKey(foot.plus(0,y,0))) put(foot.plus(0,y,0),finish+(y==2?"_stripe":"_frame"),0);
            }
            if(r.height()>5) {
                Point light=o.plus(sx*4,r.height(),sz*4);
                if(floors.contains(o.plus(sx*4,0,sz*4)) && !tiles.containsKey(light))
                    put(light,r.state()==State.POWERLESS?"failed":r.state()==State.QUARANTINED?"signal":"strip",sz==1?1:0);
            }
        }
        if(r.state()==State.EVACUATED || r.state()==State.LEAK || r.state()==State.DAMAGED ||
                r.state()==State.SHATTERED || r.state()==State.QUARANTINED) {
            for(int i=2;i<=4;i++) {
                Point foot=o.plus(-i,0,2);
                if(!clear(foot)) continue;
                if(r.state()==State.LEAK || r.state()==State.QUARANTINED)
                    tiles.put(foot,new Tile(r.state()==State.LEAK?"med_track":finish+"_hazard",0));
                else put(foot.plus(0,1,0),r.state()==State.EVACUATED?"papers":"debris",i);
            }
        }
    }

    private static final Map<String,List<String>> SURFACES=Map.of(
            "papers",List.of("papers","pencils","badge","keys","stationery"),
            "coffee",List.of("coffee","tipped","flask","cups"),
            "journal",List.of("journal","pad","clipboard","calendar"),
            "folder",List.of("folder","binders","clipboard"),
            "parcel",List.of("parcel","dispatch","tape","wrap"),
            "kit",List.of("kit","gauze","gloves","packs"),
            "tray",List.of("tray","cups","lunch"),
            "tools",List.of("tools","spanner","battery","circuit"));

    private static final Map<String,String> UPPER=Map.ofEntries(
            Map.entry("capsule","capsule_crown"),Map.entry("tank","tank_cap"),
            Map.entry("locker","locker_top"),Map.entry("open_locker","locker_top"),
            Map.entry("med_cabinet","med_top"),Map.entry("cooler","cold_top"),
            Map.entry("fridge","cold_top"),Map.entry("shelf","archive_top"),
            Map.entry("cabinet","archive_top"),Map.entry("electric","open_panel"),
            Map.entry("motor","transducer"),Map.entry("fan","exhaust"),Map.entry("rack","server_bank"));

    private void connect(Room r,Point p,String top,int turn) {
        if(quality==Quality.LOW || r.height()<5) return;
        // Only commit a complete run with an equipment port and a solid ceiling.
        for(int h=3;h<=r.height();h++) if(tiles.containsKey(p.plus(0,h-1,0))) return;
        for(int h=3;h<=r.height();h++) {
            boolean end=h==r.height();
            String module=switch(top) {
                case "exhaust" -> end?"duct_cap":"riser";
                case "capsule_crown" -> end?"socket":h==3?"valve":"collar";
                case "server_bank" -> end?"junction":h==3?"loom":"conduit";
                default -> null;
            };
            if(module==null) return;
            put(p.plus(0,h-1,0),module,turn);
        }
    }

    private boolean install(Room r,Assembly a,int q,Random random,boolean extra) {
        int sx=q==0 || q==3?1:-1,sz=q<2?-1:1;
        boolean along=switch(r.pattern()) {
            case 0 -> true;
            case 1 -> false;
            case 2 -> q%2==0;
            case 3 -> q<2;
            default -> q==0 || q==3;
        };
        int inset=r.pattern()>=3?1:0;
        boolean mirror=random.nextBoolean();
        int shift=random.nextInt(2);
        for(int attempt=0;attempt<(extra?2:6);attempt++,along=!along) {
            int columns=3-attempt/2;
            int turn=along?(sz<0?0:2):(sx>0?1:3);
            int length=along?r.d():r.w();
            for(int k=extra?4:length-1-inset;k>=3;k--) for(int j=extra?0:shift;j>=0;j--) {
                Point[] positions=new Point[6];
                boolean free=true;
                for(int i=0;i<6;i++) {
                    if(columns==2 && i%3==2 || columns==1 && i%3!=1) continue;
                    int col=columns==1?0:i%3;
                    int lateral=2+j+(mirror?columns-1-col:col),depth=k-i/3;
                    Point p=center(r).plus(sx*(along?lateral:depth),1,sz*(along?depth:lateral));
                    positions[i]=p;
                    if(extra && tiles.containsKey(p.plus(sx*(along?0:1),0,sz*(along?1:0)))) {free=false;break;}
                    if(!floors.contains(p.plus(0,-1,0)) || tiles.containsKey(p) || tiles.containsKey(p.plus(0,1,0))
                            || r.height()==10 && r.id()==0 && p.z()>=5) {free=false;break;}
                }
                if(!free) continue;
                for(int i=0;i<6;i++) {
                    if(positions[i]==null) continue;
                    String[] parts=a.cells[i].split("/");
                    if(parts[0].equals("-")) continue;
                    int facing=switch(parts[0]) {
                        case "chair","operator","patient","workseat" -> turn+2;
                        case "visitor" -> turn+(i==0?1:3)*(mirror?-1:1)*sx*sz*(along?1:-1);
                        default -> turn;
                    };
                    put(positions[i],parts[0],facing);
                    if(parts.length>1 || UPPER.containsKey(parts[0])) {
                        String top=parts.length>1?parts[1]:UPPER.get(parts[0]);
                        var pool=SURFACES.get(top);
                        if(pool!=null) {
                            if(!extras || quality==Quality.LOW) continue;
                            if(parts[0].equals("medical") && top.equals("tray")) pool=SURFACES.get("kit");
                            var decor=stream(plan.seed(),r.id(),positions[i].hashCode());
                            if(quality==Quality.MEDIUM && decor.nextBoolean()) continue;
                            top=pool.get(decor.nextInt(pool.size()));
                        }
                        if(top.equals("pc") && (r.state()==State.POWERLESS || r.state()==State.ABANDONED)) top="off";
                        put(positions[i].plus(0,1,0),top,turn);
                        connect(r,positions[i],top,turn);
                    }
                }
                return true;
            }
        }
        return false;
    }

    private boolean clear(Point p) {
        return floors.contains(p) && !tiles.containsKey(p.plus(0,1,0)) &&
                !tiles.containsKey(p.plus(0,2,0)) && !tiles.containsKey(p.plus(0,3,0));
    }
    public int validate() {
        Set<Point> reached=new HashSet<>();
        ArrayDeque<Point> queue=new ArrayDeque<>();
        Point spawn=new Point(0,0,0);
        if(!clear(spawn)) throw new IllegalStateException("Deployment obstructed");
        queue.add(spawn);
        reached.add(spawn);
        while(!queue.isEmpty()) {
            Point p=queue.remove();
            for(int i=0;i<4;i++) for(int dy=-1;dy<=1;dy++) {
                Point n=p.plus(DX[i],dy,DZ[i]);
                if(clear(n) && reached.add(n)) queue.add(n);
            }
        }
        for(Room r:plan.rooms()) if(!reached.contains(center(r))) throw new IllegalStateException("Disconnected "+r);
        for(Point target:targets) {
            boolean near=false;
            for(int i=0;i<4;i++) near |= reached.contains(target.plus(DX[i],-1,DZ[i]));
            if(!near) throw new IllegalStateException("Inaccessible "+target);
        }
        return reached.size();
    }
}
