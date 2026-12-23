package ru.containmentprotocol.facility;

import java.util.*;
import ru.containmentprotocol.expedition.FacilityProfile;

/** Immutable local coordinates. No registry or server dependency. */
public record FacilityPlan(long seed, FacilityProfile profile, Layout layout, List<Room> rooms, List<Link> links) {
    public enum Layout {
        ATRIUM("..#../.###./##S##/.###./..#.."),
        SPINE(".#.#.#./S######/..#.#.."),
        RING("#####/#...#/S.#.#/#####"),
        WINGS("##.##/.#.#./.#S#./.#.#./##.##"),
        TERRACES("###.##/S#####/..#.##"),
        MESH("##.##/#.###/S##.#/.###."),
        RUPTURE("##..#/S##.#/.####/##..#");
        final String[] rows;
        Layout(String map) { rows=map.split("/"); }
    }
    public enum State { INTACT, OPERATIONAL, ABANDONED, EVACUATED, DAMAGED, SHATTERED, INFESTED, POWERLESS, QUARANTINED, LEAK }
    public enum Form { RECT, CHAMFER, OCTAGON, RECESS, CROSS, T, L, U }
    public record Room(int id,int x,int y,int z,int w,int d,int height,Form form, Suite suite,State state,int pattern) {
        public boolean contains(int i,int j) {
            int a=w-Math.abs(i), b=d-Math.abs(j);
            if (a<0 || b<0) return false;
            return switch(form) {
                case RECT -> true;
                case CHAMFER -> a+b>=2;
                case OCTAGON -> a+b>=Math.min(w,d)-2;
                case RECESS -> !(a==0 && Math.abs(j)==3);
                case CROSS -> Math.abs(i)<=5 || Math.abs(j)<=5;
                case T -> j<=3 || Math.abs(i)<=5;
                case L -> i<=4 || j<=4;
                case U -> !(j>5 && Math.abs(i)>=3 && Math.abs(i)<=4);
            };
        }
        public String label() {return suite.zone+"-"+(y==0?"1":"2")+String.format(Locale.ROOT,"%02d",id);}
    }
    public record Link(Room a, Room b) {}
    public static Random stream(long seed,int id,int stage) {
        long v=seed + 0x9e3779b97f4a7c15L*(id+1)+0xd1b54a32d192ed03L*stage;
        v=(v^(v>>>30))*0xbf58476d1ce4e5b9L;
        v=(v^(v>>>27))*0x94d049bb133111ebL;
        return new Random(v^(v>>>31));
    }
    public static FacilityPlan make(long seed, FacilityProfile p, boolean stairs) {
        Random rng=stream(seed,p.ordinal(),0);
        Layout l=rng.nextInt(4)==0 ? switch(p) {
            case BIOS -> Layout.ATRIUM;
            case MEDEA -> Layout.WINGS;
            case GENESIS -> Layout.RUPTURE;
            case ZERO -> Layout.TERRACES;
        } : Layout.values()[rng.nextInt(Layout.values().length)];
        List<int[]> cells=new ArrayList<>();
        for(int z=0;z<l.rows.length;z++) for(int x=0;x<l.rows[z].length();x++) {
            char c=l.rows[z].charAt(x);
            if(c!='.') cells.add(c=='S'?0:cells.size(),new int[]{x,z});
        }
        // Vary the periphery without cutting articulation points.
        int[] spur=cells.get(1+rng.nextInt(cells.size()-1));
        if(rng.nextBoolean()) for(int[] dir:new int[][]{{0,-1},{1,0},{-1,0},{0,1}}) {
            int[] extra={spur[0]+dir[0],spur[1]+dir[1]};
            if(cells.stream().noneMatch(v->Arrays.equals(v,extra))) { cells.add(extra); break; }
        }
        boolean levels=stairs && (l==Layout.TERRACES || rng.nextInt(4)==0);
        int sign=rng.nextBoolean()?1:-1;
        var rooms=new ArrayList<Room>();
        var links=new ArrayList<Link>();
        var used=EnumSet.noneOf(Suite.class);
        int[] epicentre=cells.get(1+rng.nextInt(cells.size()-1));
        for(int[] c:cells) {
            int id=rooms.size();
            int x=(c[0]-cells.get(0)[0])*sign*26,z=(c[1]-cells.get(0)[1])*26;
            int y=levels && c[0]>=3?6:0;
            Random shape=stream(seed,id,1), damage=stream(seed,id,2);
            Suite s=Suite.choose(p,id,c[0],used,stream(seed,id,3));
            used.add(s);
            int dist=Math.abs(c[0]-epicentre[0])+Math.abs(c[1]-epicentre[1]);
            State state=id==0?State.OPERATIONAL:dist<=1 ?
                    (p==FacilityProfile.GENESIS || p==FacilityProfile.ZERO ? State.INFESTED :
                            dist==0?State.SHATTERED:State.DAMAGED) : State.values()[damage.nextInt(10)];
            if(state==State.INFESTED && p!=FacilityProfile.GENESIS && p!=FacilityProfile.ZERO) state=State.EVACUATED;
            boolean hub=id==0 && l==Layout.ATRIUM;
            Room r=new Room(id,x,y,z,hub?10:7+shape.nextInt(3),hub?10:7+shape.nextInt(3),
                    hub?10:s.height+shape.nextInt(2),hub?Form.CHAMFER:Form.values()[shape.nextInt(8)],
                    s,state,stream(seed,id,4).nextInt(s.zone.equals("LAB")||s.zone.equals("ADM")?5:3));
            for(Room other:rooms) if(Math.abs(x-other.x)+Math.abs(z-other.z)==26)
                links.add(new Link(other,r));
            rooms.add(r);
        }
        return new FacilityPlan(seed,p,l,List.copyOf(rooms),List.copyOf(links));
    }
}
