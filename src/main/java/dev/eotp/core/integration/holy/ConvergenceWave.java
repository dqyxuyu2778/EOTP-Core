package dev.eotp.core.integration.holy;

import static java.lang.Math.*;

/** The front, debris release and damage sample the same smooth expanding boundary.
 * t is measured in seconds after contact. No client or Minecraft class is loaded here. */
public final class ConvergenceWave {
    public static final double RADIUS=7.5, GROW=3.20, RELEASE=3.45, END=4.55;
    private ConvergenceWave(){}
    private static double smooth(double x){
        x=clamp(x,0.,1.);
        return x*x*(3.-2.*x);
    }
    public static double radius(double t) {
        if(t<0||t>=END) return 0;
        // Match the leading edge to the orb. Brief impact, then a long pushing front.
        double u=min(t/GROW,1.);
        double shell=.106*smooth(t/.101)+.894*(.42*u+.58*smooth(u));
        return RADIUS*shell*(1.-smooth((t-RELEASE)/(END-RELEASE)));
    }
    public static double arrival(double distance) {
        if (distance<=0.)return 0.;
        if (distance>=RADIUS)return GROW;
        double l=0.,r=GROW;
        for(int i=0;i<14;i++){
            double m=(l+r)*.5;
            if(radius(m)<distance)l=m;else r=m;
        }
        return (l+r)*.5;
    }
    // In degrees. Only move the view, not the aim or player. No per-frame randomness.
    public static double shake(double t,double distance,boolean small){
        if(t<0.||t>END+.33)return 0;
        double near=1.-smooth((distance-6.)/(small?24.:45.));
        double attack=smooth(t/.041)*exp(-t*4.67);
        double engine=(.36+.10*sin(t*11.1)+.037*sin(t*14.))*smooth(t/.135)*(1.-smooth((t-3.04)/.68));
        double stop=smooth((t-4.26)/.16)*exp(-max(t-4.42,0.)*8.11)*(1.-smooth((t-4.49)/.39));
        return (small?.46:.89)*near*(1.17*attack+engine+.52*stop);
    }
    public static double pitch(double t){return .75*sin(43.1*t)+.25*sin(66.5*t);}
    public static double yaw(double t){return .41*sin(36.37*t+.1)+.19*sin(76.4*t);}
    public static double roll(double t){return .18*sin(24.7*t+.5);}
    public static double landing(int i){return .4+1.28*i+1.47;}
    public static double landingX(int i){return (i==0?-60.:i==1?-18.:34.)/16.;}
    public static double landingZ(int i){return (i==0?-149.:i==1?-218.:-278.)/16.;}
}
