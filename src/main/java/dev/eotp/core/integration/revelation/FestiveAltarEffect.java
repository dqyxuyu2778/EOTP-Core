package dev.eotp.core.integration.revelation;

import java.util.stream.IntStream;

/** Evaluates the approved 85 independent paths and the white descent in altar-local coordinates. */
final class FestiveAltarEffect {
    private static final double TAU = Math.PI * 2;
    private record Flake(double birth, double life, double angle, double distance, double height,
                         double phase, double spin) {}
    private static final Flake[] SNOW = IntStream.range(0, 85).mapToObj(i -> new Flake(
        -.7 + i*.049 + noise(i+7,2)*.16, 2.9 + noise(i+7,4)*1.35, TAU*noise(i+7,5),
        .65 + 3.45*Math.sqrt(noise(i+7,11)), 5.8 + 2.25*noise(i+7,6),
        TAU*noise(i+7,8), (noise(i+7,9)-.5)*1.5)).toArray(Flake[]::new);

    private static double noise(int i,int j) {
        double v=Math.sin(i*127.1+j*311.7)*43758.5453;
        return v-Math.floor(v);
    }
    private static double ramp(double a,double b,double t) {
        double f=Math.clamp((t-a)/(b-a),0,1);
        return f*f*(3-2*f);
    }
    static double sealOpacity(double t) {return ramp(0,.62,t)*(1-ramp(8.85,9.7,t));}

    static int emitter(String name){
        if(name.equals("white_descent"))return SNOW.length;
        if(!name.startsWith("snow_"))return -1;
        int index=Integer.parseInt(name.substring(5));
        if(index<0 || index>=SNOW.length)throw new IllegalArgumentException("Invalid flake "+name);
        return index;
    }

    // The Blockbench bind mesh stores the colour, radius, UVs and white shell.
    // Place it directly from time, independent of the order of visible altars.
    static void sample(int index,double t,float[] v){
        double scale;
        if(index==SNOW.length){
            v[0]=v[2]=v[3]=v[4]=v[5]=0;
            v[1]=(float)(5.55*(1-ramp(5.63,7.04,t)));
            scale=ramp(5.40,5.87,t)*(1-ramp(7.10,8.86,t));
        } else {
            Flake f=SNOW[index];
            double u=Math.clamp((t-f.birth)/f.life,0.,1.);
            double a=f.angle+.22*Math.sin(3.3*u+f.phase);
            v[0]=(float)(Math.cos(a)*f.distance+.20*Math.sin(5*u+f.phase));
            v[1]=(float)(.12+f.height*(1-u)+.13*Math.sin(8*u+f.phase)*Math.sin(Math.PI*u));
            v[2]=(float)(Math.sin(a)*f.distance+.19*Math.cos(6*u+f.phase));
            v[3]=0;v[4]=24;v[5]=(float)Math.toDegrees(-f.phase-t*f.spin);
            scale=ramp(0,.10,u)*(1-ramp(.84,1,u))*(1-ramp(5.7,6.73,t));
        }
        v[6]=v[7]=v[8]=(float)Math.max(.0001,scale);
    }
}
