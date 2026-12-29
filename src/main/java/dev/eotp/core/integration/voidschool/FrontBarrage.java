package dev.eotp.core.integration.voidschool;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import static java.lang.Math.*;

/**
 * Targeting in a caster-local plane. Units: blocks from the feet at cast onset.
 * The 24 x 24 envelope is an adaptation, not a measurement in game-engine units.
 * A shot takes a snapshot. Once released the weapon is ballistic.
 */
public final class FrontBarrage {
    public static final int COUNT=8;
    public static final double RADIUS=1.98, DEPTH=24., EDGE=12.;
    public record Point(int id,double x,double y,double z) { }
    // About seven ticks in flight across the arena. Only the original launch heading is used.
    public static double speed(double length){return clamp(length/6.99,.34,5.8);}
    private FrontBarrage(){}
    public static double halfWidth(double forward){
        return min(EDGE,5.2+.54*max(0,forward));
    }
    public static boolean contains(double x,double y,double z){
        return z>=0 && z<=DEPTH && abs(x)<=halfWidth(z) && y>=-7. && y<=12.;
    }
    private static double hash(int s){
        int x=s*0x9e3779b9+0x629ef3d;
        x^=x>>>16;x*=0x7feb352d;x^=x>>>15;x*=0x846ca68b;
        return ((x^(x>>>16))&0x7fffffff)/2147483648.;
    }
    private static boolean separate(Point p,List<Point> points,double r){
        for(Point o:points){
            double dx=p.x-o.x,dy=p.y-o.y,dz=p.z-o.z;
            if(dx*dx+dz*dz+dy*dy<r*r)return false;
        }
        return true;
    }
    public static List<Point> plan(int wave,List<Point> targets){
        var list=new ArrayList<Point>(targets.size());
        for(Point p:targets)if(contains(p.x,p.y,p.z))list.add(p);
        list.sort(Comparator.comparingDouble((Point p)->atan2(p.x,p.z)).thenComparingInt(Point::id));
        var chosen=new ArrayList<Point>(COUNT);
        // Cycle through disjoint groups. A crowd on the centreline cannot consume all eight shots.
        int n=list.size();
        for(int step=0;step<n && chosen.size()<COUNT;step++){
            int k=(int)((long)step*n/min(COUNT,n));
            if(n>COUNT){
                int lane=step%COUNT;
                int lo=lane*n/COUNT,hi=(lane+1)*n/COUNT;
                k=lo+floorMod(wave+step/COUNT,hi-lo);
            }
            var p=list.get(k);
            // Stagger one open lane per four sweeps. A stationary front is peppered
            // from front to back rather than reusing exactly the same points.
            if(n>1 && floorMod(wave+3*p.id,4)==0)continue;
            if(separate(p,chosen,RADIUS*1.04))chosen.add(p);
        }
        // Fill unoccupied lanes with ground impacts. No cursor, no target and a lone
        // target all retain the same frontal footprint. Never put eight impacts on one mob.
        for(int attempt=0;chosen.size()<COUNT && attempt<96;attempt++){
            int token=wave*253+attempt*17+18;
            int col=floorMod(wave+3*attempt,4),row=floorMod(wave+attempt/4,2);
            double depth=2.+(row+.08+.84*hash(token))*10.0;
            double width=halfWidth(depth)-1.6;
            double dx=width*((col+.07+.86*hash(token+4))*.5-1.);
            var p=new Point(-1,dx,0.,depth);
            if(separate(p,chosen,attempt<36?RADIUS*1.92:RADIUS*1.29))chosen.add(p);
        }
        // A disjoint fallback lattice cannot be exhausted by seven impacts.
        for(int i=0;chosen.size()<COUNT&&i<12;i++) {
            Point p=new Point(-1,5.25*(i%3-1),0.,3.25+(i/3)*5.9);
            if(separate(p,chosen,RADIUS*1.04))chosen.add(p);
        }
        chosen.sort(Comparator.comparingDouble(Point::x));
        return chosen;
    }
    // This permutation spans the alternating columns of the twenty-by-six gate wall.
    public static Point pick(List<Point> points,int gateSlot,int wave){
        int start=floorMod(wave,15);
        int rank=0;
        for(int i=0;i<COUNT;i++){
            int j=start+15*i;
            if(j%20<gateSlot%20 || (j%20==gateSlot%20&&j<gateSlot))rank++;
        }
        return points.get(min(rank,COUNT-1));
    }
}
