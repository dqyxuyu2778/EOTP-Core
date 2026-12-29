package dev.eotp.core.integration.aoaspells;

/** World-space anchor for the two portal tracks of sigil_void_array.rig.gz.
 * One circuit uses 15 outer and 8 inner gates. The middle runes carry no shots. */
public final class ScrollOrbit {
    public static final int PERIOD=1800, GATES=23;
    public static final double UNIT=.002926125/.012, BACK=.32+.044*UNIT, Y=1.181;
    private ScrollOrbit(){}
    public record Offset(double x,double y,double back) {}
    // PlayerRenderer's 15/16 scale, crouch offset and HumanoidModel.body transform.
    public static Offset offset(int node,double time,double scale,boolean crouch) {
        double factor=.9375*scale;
        double y=.32-up(node,time);
        double pitch=crouch?.5:0;
        double h=1.501-(crouch?.2:0)-y*Math.cos(pitch)+BACK*Math.sin(pitch);
        return new Offset(right(node,time)*factor,h*factor-(crouch?.125*scale:0),
                (BACK*Math.cos(pitch)+y*Math.sin(pitch))*factor);
    }
    public static int node(int shot) {
        int n=Math.floorMod(shot,GATES);
        return n%3==1 ? 15+n/3 : n-n/3-(n%3==2?1:0);
    }
    public static double seconds(long gameTick,float partial) {
        return (Math.floorMod(gameTick,PERIOD)+partial)/20.;
    }
    public static double angle(int node,double seconds) {
        boolean inner=node>=15;
        return Math.toRadians(90.-(inner?45.*(node-15):24.*node)-(inner?24.:8.)*seconds);
    }
    public static double radius(int node) { return (node>=15?2.256:4.044)*UNIT; }
    public static double right(int node,double seconds) { return radius(node)*Math.cos(angle(node,seconds)); }
    public static double up(int node,double seconds) { return radius(node)*Math.sin(angle(node,seconds)); }

    /** Each of six shots leaves along a separate ray. The normal Iron steering takes over in flight. */
    public static double spread(int pellet) { return Math.tan(Math.toRadians((Math.floorMod(pellet,6)-2.5)*4.8)); }
    public static double rise(int pellet) { return (.5-(pellet&1))*.115; }
}
