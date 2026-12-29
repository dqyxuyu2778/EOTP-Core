package dev.eotp.core.integration.revelation;

import static java.lang.Math.*;

/**
 * The discharge on block placement, evaluated on the same curling surface as the
 * original Stormflash shot. Position is relative to the altar's centre in blocks.
 * A single renderer owns the scratch space; no per-vertex objects or pose tables.
 */
final class StormflashWave {
    interface Sink { void vertex(float x,float y,float z,int argb); }
    private static final int[] WASH={0x64dfff,0x35aaff,0x457aea,0x756ce0};
    private static final double[] THICKNESS={3.30,1.62,.65};
    private static final double[] ALPHA={.17,.63,1};
    private static final int[] BRIGHT={0x447bff,0x37b8ff,0xd8ffff}, COOL={0x447bff,0x908dff,0xc5dfff};
    private static final double PLACE=6.24, SPAN=1.2;
    private final double[] points=new double[19*3];
    private double u,radius,base,height,clock,strength,mix;
    private int epoch;
    private static double ease(double x){x=clamp(x,0.,1.);return x*x*(3-2*x);}
    private static double hash(int n,int seed){
        double h=sin(n*127.1+seed*311.7)*43758.5453;
        return h-floor(h);
    }
    private double noise(int n){
        double lo=hash(n,13+epoch),hi=hash(n,14+epoch);
        return (lo+(hi-lo)*mix)*2-1;
    }
    private void field(int i,double a,double v){
        double h=height*(.96+.15*cos(3*a-5*u)+.10*sin(7*a+3*u));
        double r=radius*(1+.017*sin(5*a-4*u))*(1-.22*v)+.19*h*sin(PI*v);
        points[3*i]=r*cos(a);
        points[3*i+1]=base+h*(v+.27*sin(1.5*PI*v));
        points[3*i+2]=r*sin(a);
    }
    private void point(Sink out,int i,int color,double dx,double dz){
        out.vertex((float)(points[i]+dx),(float)points[i+1],(float)(points[i+2]+dz),color);
    }
    private void strip(Sink out,int start,int end,double power,double width,boolean cool){
        for(int layer=0;layer<3;layer++){
            int a=(int)round(255*power*strength*ALPHA[layer]);
            if(a<8)continue;
            int color=a<<24 | (cool?COOL:BRIGHT)[layer];
            double half=max(.006,.5*width*THICKNESS[layer]);
            for(int i=start*3;i<end*3;i+=3){
                double x=points[i+3]-points[i],z=points[i+5]-points[i+2];
                double scale=half/sqrt(max(1.e-18,x*x+z*z)), sx=-z*scale,sz=x*scale;
                point(out,i,color,-sx,-sz); point(out,i+3,color,-sx,-sz);
                point(out,i+3,color,sx,sz); point(out,i,color,sx,sz);
            }
        }
    }
    static boolean visible(double t){return t>PLACE && t<PLACE+SPAN;}
    void draw(double t,Sink out){
        if(!visible(t))return;
        double age=t-PLACE;
        u=age/SPAN;
        double travel=1-pow(1-u,2.1);
        radius=.16+10.7*travel;
        base=.09+2.41*exp(-.4*radius);
        strength=ease(age/.045)*(1-ease((u-.47)/.53));
        height=.25+1.24*pow(sin(PI*travel),.7);
        clock=age*14;
        epoch=(int)floor(clock);
        mix=ease((clock-epoch-.28)/.57);
        for(int j=0;j<80;j++){
            double a=j*TAU/80,b=(j+1)*TAU/80;
            double flux=.5+.5*cos(6*a-12*u+.74*sin(2*a+u));flux*=flux;
            for(int row=0;row<4;row++){
                int alpha=(int)round(255*strength*(.10+.16*flux)*(row==0?1.45:1.));
                if(alpha<8)continue;
                int color=alpha<<24 | WASH[row];
                double lo=row*.25,hi=lo+.25;
                field(0,a,lo);field(1,b,lo);field(2,b,hi);field(3,a,hi);
                for(int n=0;n<12;n+=3)point(out,n,color,0,0);
            }
            if(j%2==0){
                field(0,a,.016);field(1,b,.016);field(2,b+TAU/80,.016);
                strip(out,0,2,.45+.38*flux,.045,false);
            }
        }
        for(int k=0;k<12;k++){
            double hub=k*TAU/12+.17*sin(k*5.6)+.5*u;
            double x=.5+.5*cos(clock*1.9+k*2.4),pulse=.35+.65*x*x;
            for(int j=0;j<=9;j++){
                double p=j/9.;
                field(j,hub+p*(.31+.15*pulse),.21+.47*p+.22*noise(k*39+j));
            }
            for(int j=0;j<9;j+=3)strip(out,j,j+3,pulse,.049,k%4==0);
            if(pulse>.49){
                field(4,hub+.10,.63);field(5,hub+.17,.51);
                field(6,hub+.13,.92);field(7,hub+.19,1.06);
                strip(out,3,7,pulse*.74,.030,k%4==0);
            }
        }
        for(int k=0;k<14;k++){
            double a=k*TAU/14+.20*u;
            for(int j=0;j<=18;j++){
                double v=j/18.,arc=sin(v*PI),shrink=1-.23*v*v;
                field(j,a+.155*v+.046*arc,v);
                points[j*3]*=shrink;
                points[j*3+2]*=shrink;
                points[j*3+1]+=height*(.88*arc-.64*v*v);
            }
            strip(out,0,9,.28,.024,true);
            strip(out,9,18,.44,.022,true);
        }
    }
}
