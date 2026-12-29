package dev.eotp.core.integration.holy;

import java.util.Arrays;

public final class FeatherArc {
    private FeatherArc(){}
    static final int[][] PATH_X = {{0,26,105,226,329,395},{0,26,105,226,329,395},
            {0,108,175,279,351,432,502,555},{0,108,175,279,351,432,502,555},
            {0,28,105,226,269,351,432,502,555},{0,28,105,226,269,351,432,502,555}};
    static final int[][] PATH_Y = {{0,0,68,68,-7,-8},{0,0,-68,-68,-7,-8},
            {0,0,91,91,91,28,28,-10},{0,0,-99,-99,-99,-39,-39,-10},
            {0,0,68,68,91,91,28,-39,-10},{0,0,-68,-68,-99,-99,-39,28,-10}};
    static final int[] TIMES = {0,3,4,6,8,10,12,14,15,16,18,21,22,25,29,34,39};
    static final int[] DIST = {0,0,35,79,133,158,214,231,234,248,337,337,395,422,473,512,555};
    static final int[] DEPTH_X = {0,26,105,175,226,279,329};
    static final double[] DEPTH = {0,0,.45,1,1,.82,.55};
    static final double[] SPREAD = {.82,-.82,-.60,.60,1.45,-1.45};
    public static double depth(int rail,double x) {
        int end=rail<2?395:555;
        for(int k=1;k<=DEPTH_X.length;k++) {
            int r=k==DEPTH_X.length?end:DEPTH_X[k], l=DEPTH_X[k-1];
            if(x<=r) return SPREAD[rail]*lerp(DEPTH[k-1],k==DEPTH_X.length?0:DEPTH[k],Math.clamp((x-l)/(r-l),0,1));
        }
        return 0;
    }
    static double lerp(double a,double b,double t) { return a+(b-a)*t; }
    static double value(int[] xs,int[] ys,double x) {
        for(int i=1;i<xs.length;i++) if(x<=xs[i]) return lerp(ys[i-1],ys[i],(x-xs[i-1])/(xs[i]-xs[i-1]));
        return ys[ys.length-1];
    }

    private static final int[][] KNOTS=new int[PATH_X.length][];
    static {
        for(int i=0;i<PATH_X.length;i++) KNOTS[i]=java.util.stream.IntStream.concat(Arrays.stream(PATH_X[i]),
            Arrays.stream(DEPTH_X)).distinct().sorted().toArray();
    }
    public static int size(int i){return KNOTS[i].length;}
    public static int knot(int i,int k){return KNOTS[i][k];}
    public static double y(int rail,double x){return value(PATH_X[rail],PATH_Y[rail],x)*.014;}
    public static double reach(double f){return value(TIMES,DIST,Math.max(0.,f));}
    public static double at(double x){
        if(x<=0.)return 3.;
        for(int i=1;i<DIST.length;i++) if(x<=DIST[i]&&DIST[i]!=DIST[i-1])
            return lerp(TIMES[i-1],TIMES[i],(x-DIST[i-1])/(DIST[i]-DIST[i-1]));
        return TIMES[TIMES.length-1];
    }
}
