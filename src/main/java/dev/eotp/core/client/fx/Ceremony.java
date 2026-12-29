package dev.eotp.core.client.fx;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import static java.lang.Math.*;
import static dev.eotp.core.client.fx.InkMesh.*;

/** World-space ceremony, timed in the original cut's 30 Hz units. 
 * Only authored key points and rune events are retained. Shading is continuous. */
public final class Ceremony {
    private Ceremony(){}
    private record P(double x,double y,double z) {
        P lerp(P q,double t){return new P(x+(q.x-x)*t,y+(q.y-y)*t,z+(q.z-z)*t);}
    }
    private static final P ALTAR=new P(0,.99,0);
    // The authored lance was composed in a 515-pixel lens. Unproject its thirteen
    // joints once into altar space; the close-up, gate and descending shot share one axis.
    private static final P[] LANCE={
        new P(-11.468146,9.514839,-1.129341),
        new P(-10.869644,9.038335,-1.125549),
        new P(-9.328264,7.833206,-1.077547),
        new P(-7.858068,6.717813,-0.972685),
        new P(-7.085207,6.147105,-0.890454),
        new P(-6.523476,6.070487,-0.909438),
        new P(-6.895230,5.677409,-0.776278),
        new P(-6.410253,5.658777,-0.801162),
        new P(-5.753177,5.470566,-0.779919),
        new P(-6.068200,5.137472,-0.667080),
        new P(-4.477070,4.322438,-0.437393),
        new P(-5.540677,5.045237,-0.659086),
        new P(-10.408185,8.674080,-1.117181)
    };
    private static final P TIP=new P(-4.472577,4.314687,-0.440443);
    private static final P GATE=TIP.lerp(ALTAR,.47);
    private static final int[][] EDGES={{0,1},{1,12},{12,2},{2,3},{3,4},{4,5},{5,7},{4,6},{6,7},{7,8},{7,9},{8,10},{9,10},{7,11},{11,10}};

    private static final double[][] RUNE_EVENTS={
        {-0.28000,0.68847,1.39642,-1.28909,2.28129,0.18017,0.40952,4.02279,4.28296},
        {-0.23377,1.38326,-3.59859,-0.03541,2.60668,0.29619,0.26853,-1.46609,2.94634},
        {-0.18114,0.74703,-2.47323,0.73076,2.12346,0.37793,0.43917,-3.85775,5.88375},
        {-0.02386,0.85606,1.01858,1.43074,2.09941,0.24799,0.22387,10.43650,2.92647},
        {0.03203,0.84922,1.00889,0.21043,1.26359,0.46764,0.24778,9.93192,3.77178},
        {0.06864,1.55477,-1.32123,1.29562,2.08448,0.18602,0.42605,-7.80463,1.81922},
        {0.10068,1.07769,3.14986,-0.06700,1.61812,0.38815,0.41327,-2.74256,5.57931},
        {0.26703,1.51836,-0.28627,-3.10573,1.25067,0.24901,0.25877,-0.23038,6.12164},
        {0.42122,1.19847,-3.05490,-1.14908,1.88549,0.26363,0.41989,-7.25855,4.43350},
        {0.47798,1.67483,1.58643,-2.25204,2.61373,0.25870,0.38139,16.63023,0.65527},
        {0.65259,1.17454,1.57014,-3.01137,1.87534,0.20480,0.25246,12.47798,0.03463},
        {0.75862,1.39469,-0.68855,1.20275,1.75875,0.49183,0.39418,-8.00583,0.02794},
        {0.81144,0.86399,1.58655,0.05207,2.58566,0.50170,0.22487,11.86596,1.42392},
        {0.98354,0.84572,-0.71419,1.14628,1.36697,0.35675,0.34722,-4.98176,2.62074},
        {1.00964,0.66245,0.18608,-2.41597,2.45641,0.43934,0.37727,13.39681,4.31063},
        {1.07663,1.26887,3.47805,-0.95046,1.59818,0.46041,0.40135,13.91271,0.08336},
        {1.16056,0.78194,2.64142,0.09790,1.51503,0.17025,0.41297,4.92648,2.10598},
        {1.24289,1.54403,2.79915,0.64826,2.45259,0.46835,0.30918,-15.94213,0.41414},
        {1.42698,1.04392,-0.31327,-3.51241,2.57363,0.43888,0.38371,-17.08307,1.92185},
        {1.54471,1.56822,3.17724,-1.02704,2.39670,0.47132,0.39644,-0.72620,5.79303},
        {1.57945,1.09865,-0.92677,-0.60049,1.76182,0.31206,0.35395,7.21071,0.74785},
        {1.93427,1.55808,-2.70675,-0.65847,1.25881,0.23165,0.24844,10.95991,0.64096},
        {2.07314,0.68266,1.79397,1.50338,2.08975,0.49784,0.41636,-10.74926,1.71414},
        {2.12966,1.61337,0.17119,2.50157,2.78999,0.26956,0.34023,16.69095,6.11124},
        {2.17869,1.38476,-1.20254,0.23348,1.74324,0.28193,0.44122,8.83513,0.88197},
        {2.22903,1.66652,2.13920,0.66008,2.84184,0.19251,0.37540,12.79524,1.64592},
        {2.33451,1.15228,-1.28919,-0.72501,1.89242,0.27911,0.39607,15.23907,0.06574},
        {2.37869,1.61416,-1.26203,0.76825,2.15090,0.24668,0.40054,-13.67881,6.10871},
        {2.44945,1.24263,1.53409,-2.04593,2.30410,0.35256,0.28293,-7.59635,0.80757},
        {2.56320,1.63495,1.30019,1.97630,2.14448,0.31549,0.34859,8.63616,2.12824},
        {3.17921,1.52356,-1.15185,1.85467,1.98480,0.35779,0.28798,-12.93859,3.58820},
        {3.30936,1.54321,-0.18925,2.86735,1.77402,0.20389,0.22344,16.24909,6.06713},
        {3.37658,1.02122,-2.25857,-2.15053,1.73713,0.48779,0.33244,6.34282,4.53490},
        {3.42012,0.97738,-2.70375,-1.65314,2.28498,0.23377,0.33390,-5.98521,1.52849},
        {3.53669,1.49797,3.02591,1.71625,2.34949,0.50549,0.34830,0.14864,3.88877},
        {3.98914,1.33888,0.95036,1.90034,1.51992,0.51204,0.29990,16.95159,0.82643},
        {4.08339,1.46915,1.25255,1.04020,1.84357,0.50395,0.23178,-4.19683,5.25624},
        {4.25883,1.55700,1.47298,-0.02715,2.68574,0.49685,0.41442,11.76294,4.09332},
        {4.58587,1.06144,-3.77200,0.31331,1.26403,0.51471,0.38766,10.15501,0.16876},
        {4.61881,1.01470,0.06444,-1.12663,1.58175,0.27038,0.33379,15.73141,1.56887},
        {4.65005,1.35642,-3.05923,-0.92486,2.09779,0.46496,0.27542,3.32331,5.37000},
        {4.69071,1.51175,-0.04566,-1.01670,2.31411,0.39493,0.33557,2.08974,1.27450},
        {4.72132,1.68543,-1.74350,2.36997,1.74812,0.32526,0.33444,-8.44569,5.49489},
        {4.85349,0.87411,-2.32242,2.54488,2.29559,0.49205,0.34095,4.91943,0.23883},
        {5.00032,1.60495,-1.42841,1.35308,1.81999,0.41801,0.24918,1.82140,2.48376},
        {5.06043,1.68631,1.47627,-0.66813,2.28978,0.30469,0.31943,-1.45545,5.01512},
        {5.20087,0.88899,-3.19825,0.46756,2.89198,0.30506,0.37526,9.55453,5.53306},
        {5.28368,1.55107,-0.94179,0.74134,2.66157,0.44997,0.32597,14.58695,2.80177}
    };

    public static double sun(double frame){
        double t=max(0,(frame-214)/30.);
        return 6.45+1.46*(1-gate(t,2.54,4.09))+42.7*(1-pow(gate(t,.22,2.70),1.25));
    }
    private static void mote(InkMesh o,Sight s,P p,double r,double gain){
        if(r<.001||gain<.003)return;
        s.tile(o,p.x,p.y,p.z,r,r,0,alpha(-1,gain));
    }
    public static void lens(InkMesh seal,double frame){
        double t=(frame-101)/30., a=t-40/30.;
        double gate=gate(t,.67,1.12);
        if(gate<=0)return;
        int c=alpha(-1,.77*gate+gate(a,.282,.582)*(1.-gate(a,1.7,2.48)));
        Quaternionf q=new Quaternionf().rotationTo(0,1,0,(float)(ALTAR.x-TIP.x),(float)(ALTAR.y-TIP.y),(float)(ALTAR.z-TIP.z));
        seal.select(1,0,frame/30.);
        var corner=new Vector3f();
        for(int i=0;i<4;i++){
            int u=i==1||i==2?1:0,v=i>=2?1:0;
            corner.set(1.05f*(2*u-1),0,1.05f*(1-2*v)).rotate(q);
            seal.vertex(GATE.x+corner.x,GATE.y+corner.y,GATE.z+corner.z,u,v,c);
        }
    }
    // Analytically shade one convex cylinder surface. Draw only the half visible
    // from the camera to prevent back faces overdrawing the narrow white core.
    private static void shaft(InkMesh o,Sight s,P a,P b,double w0,double w1,int c){
        shaft(o,s,a,b,w0,w1,c,false);
    }
    private static void shaft(InkMesh o,Sight s,P a,P b,double w0,double w1,int c,boolean close){
        double dx=b.x-a.x,dy=b.y-a.y,dz=b.z-a.z;
        double len=sqrt(dx*dx+dy*dy+dz*dz);if(len<.0001||max(w0,w1)<.0001)return;
        dx/=len;dy/=len;dz/=len;
        double x=dy*s.nz-dz*s.ny,y=dz*s.nx-dx*s.nz,z=dx*s.ny-dy*s.nx;
        double k=sqrt(x*x+y*y+z*z);
        if(k<.00001){x=s.ax;y=s.ay;z=s.az;k=1.;}
        x/=k;y/=k;z/=k;
        double ex=y*dz-z*dy,ey=z*dx-x*dz,ez=x*dy-y*dx;
        if(close&&dx*s.nx+dy*s.ny+dz*s.nz>0){
            double ax=x,ay=y,az=z;
            for(int i=1;i<=32;i++){
                double theta=i*TAU/32.,co=cos(theta),si=sin(theta);
                double ux=x*co+ex*si,uy=y*co+ey*si,uz=z*co+ez*si;
                o.vertex(b.x,b.y,b.z,.5,1,c);
                o.vertex(b.x+ax*w1,b.y+ay*w1,b.z+az*w1,1,1,c);
                o.vertex(b.x+ux*w1,b.y+uy*w1,b.z+uz*w1,1,1,c);
                o.vertex(b.x,b.y,b.z,.5,1,c);
                ax=ux;ay=uy;az=uz;
            }
        }
        double lx=-x,ly=-y,lz=-z,u=0;
        for(int j=1;j<=24;j++){
            double m=j*PI/24.,ac=-cos(m),sc=sin(m);
            double xx=x*ac+ex*sc,yy=y*ac+ey*sc,zz=z*ac+ez*sc;
            double v=.5+.5*ac;
            o.vertex(a.x+w0*lx,a.y+w0*ly,a.z+w0*lz,u,0,c);
            o.vertex(a.x+w0*xx,a.y+w0*yy,a.z+w0*zz,v,0,c);
            o.vertex(b.x+w1*xx,b.y+w1*yy,b.z+w1*zz,v,1,c);
            o.vertex(b.x+w1*lx,b.y+w1*ly,b.z+w1*lz,u,1,c);
            lx=xx;ly=yy;lz=zz;u=v;
        }
    }
    public static void rite(InkMesh o,Sight s,int tier,double frame,boolean director){
        if(frame<101)return;
        if(tier==0){sea(o,s,frame);shock(o,(frame-163)/30.,true);}
        else if(tier==1){lance(o,s,frame);shock(o,(frame-159)/30.,false);}
        else solar(o,s,frame,director);
        AetherImpact.ritual(o,s,tier,(frame-(tier==0?163:tier==1?159:350))/30.);
    }
    /** Smoothly feather a shaft, including its tips. Only the light around the
     * sleeve is added. Occlusion and the axial profile are carried by the sleeve. */
    private static void scatter(InkMesh o,Sight s,P p,P q,double w0,double w1,double k0,double k1){
        if(k0+k1<.005)return;
        double x=q.x-p.x,y=q.y-p.y,z=q.z-p.z;
        double dx=s.ax*x+s.ay*y+s.az*z,dy=s.bx*x+s.by*y+s.bz*z;
        double d=hypot(dx,dy); if(d<.000001)return;
        dx/=d;dy/=d;
        double rx=dx*s.ax+dy*s.bx,ry=dx*s.ay+dy*s.by,rz=dx*s.az+dy*s.bz;
        double ux=dx*s.bx-dy*s.ax,uy=dx*s.by-dy*s.ay,uz=dx*s.bz-dy*s.az;
        double weight=1.-exp(-d/(.44*(w0+w1)));
        int c0=alpha(-1,k0*weight),c1=alpha(-1,k1*weight);
        for(int i=-1;i<=1;i++)for(int j=0;j<4;j++){
            int u=i+(j==1||j==2?1:0),v=j>=2?1:0;
            P c=u<=0?p:q;
            double w=u<=0?w0:w1;
            double slide=u==-1?-w:u==2?w:0,pad=w*(v*2.-1);
            o.vertex(c.x+slide*rx+pad*ux,c.y+slide*ry+pad*uy,c.z+slide*rz+pad*uz,u,v,u<=0?c0:c1);
        }
    }
    private static void lance(InkMesh o,Sight s,double frame){
        double t=(frame-101)/30.,age=t-40/30.,travel=unit(age/.60),power=1.-gate(age,1.7,2.48);
        double grow=gate(age,.282,.582);
        double zoom=.426-.185*gate(frame,124,136)+.759*gate(frame,142,157);
        double glint=.24+zoom*1.15;
        for(int i=0;i<EDGES.length;i++){
            double progress=i/(EDGES.length-1.);
            double delay=.10+.48*(1-pow(1-progress,2.65));
            double f=1.-pow(1.-unit((t-delay)/(.11+.07*(1-progress))),3);
            if(f<=0)continue;
            P a=LANCE[EDGES[i][0]],b=a.lerp(LANCE[EDGES[i][1]],f);
            o.select(8,1,t);
            scatter(o,s,a,b,glint,glint,.097,.107);
            o.select(1,1,t);
            s.thread(o,a.x,a.y,a.z,b.x,b.y,b.z,.072,.072,-1,-1);
            if(f<1){o.select(2,1,t);mote(o,s,b,.13,1.);}
        }
        o.select(2,1,t);
        for(int i=0;i<LANCE.length;i++){
            int first=0;
            while(first<EDGES.length-1&&EDGES[first][0]!=i&&EDGES[first][1]!=i)first++;
            double delay=.1+.48*(1-pow(1.-(double)first/(EDGES.length-1),2.65));
            double op=.29+.71*gate(t,delay,delay+.12);
            mote(o,s,LANCE[i],(i==0||i==4||i==10?.23:.126)*op,op);
        }
        mote(o,s,TIP,.45*gate(t,.79,1.26)*(1-gate(t,1.6,2.25)),1.);
        o.select(9,1,t);
        mote(o,s,TIP,.23+zoom*2.45,.329*gate(t,.55,1.21)*(1.-gate(age,0,1.68))*(1.-.68*gate(age,.66,.738)));
        if(age<0||power<=0)return;
        P head=TIP.lerp(ALTAR,travel);
        int c=alpha(-1,power);
        double haze=.29+.873*zoom;
        double quench=1.-.678*gate(age,.66,.738);
        double light=power*quench;
        o.select(8,1,t);
        scatter(o,s,TIP,head,haze,haze*(.93+.17*grow),light,.963*light);
        o.select(9,1,t);
        mote(o,s,head,haze*.84,.106*light);
        if(travel>.47)mote(o,s,GATE,haze*.89,.098*light);
        o.select(3,1,t);
        if(travel<=.47)shaft(o,s,TIP,head,.052,.052+.089*travel,c,true);
        else{
            shaft(o,s,TIP,GATE,.052,.096,c);
            shaft(o,s,GATE,head,(.065+.055*grow)*1.48,(.065+.29*grow*(travel-.47)/.53)*1.48,c,true);
            if(travel>=1){
                o.select(2,1,t);
                mote(o,s,ALTAR,.51*power,power);
            }
        }
    }
    private static void sea(InkMesh o,Sight s,double frame){
        double t=(frame-101)/30.;
        o.select(0,0,t);
        for(double[] event:RUNE_EVENTS){
            double age=t-event[0],life=event[1];
            if(age<=0||age>=life)continue;
            double u=age/life,opacity=gate(age,0,.14)*(1-gate(u,.62,1.));
            double x=event[2]+.085*sin(2*age+event[8]),y=event[4]+event[5]*u,z=event[3]+.08*cos(age+event[8]);
            double angle=toRadians(event[7]+5*sin(age+event[8]));
            double r=event[6]*.772;
            s.tile(o,x,y,z,r,r*1.14,angle,alpha(-1,opacity));
        }
        double dt=t-62/30.;if(dt<0)return;
        double q=.10+min(dt,.60)+.46*max(0,dt-.60);
        double power=1-gate(q,.69,1.34),r=(.79+.24*exp(-5*q))*pow(power,.65);
        o.select(3,0,t);
        shaft(o,s,new P(0,65,0),new P(0,1,0),1.5*r,1.45*r,alpha(-1,power));
        o.select(9,0,t);
        mote(o,s,new P(0,1.35,0),2.15*r,power*.82);
        o.select(1,0,t);
        for(int j=0;j<24&&r>.01;j++){
            double a=j*2.39996,y=1.+(j*.63+q*(6.3+j*.075))%8.;
            double x=r*1.17*cos(a),z=r*1.17*sin(a);
            int c=alpha(-1,power);
            s.thread(o,x,y,z,x+.03*cos(a),y+.52,z+.03*sin(a),.043,.023,c,0x00ffffff);
        }
        for(int j=0;j<62&&q<1.15;j++){
            double a=j*2.39996,rad=q*(2.7+(j*13%19)*.21),y=1+q*(1.4+(j*11%27)*.12)-4*q*q;
            if(y<=.05)continue;
            double x=rad*cos(a),z=rad*sin(a);int c=alpha(-1,1.-q*.68);
            s.thread(o,x,y,z,x-.22*cos(a),y+.03,z-.22*sin(a),.082,.017,c,0xffffff);
        }
    }
    private static void solar(InkMesh o,Sight s,double frame,boolean director){
        double age=(frame-346)/30.;
        double power=1.-gate(age,1.49,2.13);
        P sun=new P(0,sun(frame),0);
        if(!director){
            double a=(frame-214)/30.;
            double r=3.60;
            double op=gate(a,-1.54,-.985)*(1.-gate(a,6.15,7.08));
            if(op>0){
                o.select(5,2,frame/30.);
                s.tile(o,sun.x,sun.y,sun.z,2*r,2*r,0,alpha(-1,op));
                if(a>1.025&&a<4.46){
                    o.select(7,2,frame/30.);
                    s.tile(o,sun.x,sun.y,sun.z,13*r,13*r,0,alpha(-1,op));
                }
            }
        }
        if(age<=0||power<=0)return;
        P head=sun.lerp(ALTAR,unit((frame-346)/4.));
        double near=(.27+.34*gate(age,0,.32))*power,far=(.55+.36*gate(age,0,.39))*power;
        double plasma=gate(age,0,.13)*(1.-gate(age,1.38,2.01));
        if(plasma>0){
            // The corona now belongs to the solar limb in both views.
            o.select(1,2,age);
            for(int j=0;j<7;j++){
                double x=0,y=sun.y,z=0;
                for(int k=1;k<=27;k++){
                    double u=k/27.,a=u*13.-age*11.+j*TAU/7,amp=(.09+.47*u)*power;
                    double xx=sin(a)*amp,yy=sun.y+u*(head.y-sun.y),zz=cos(a)*amp;
                    int c=alpha(-1,plasma*.84);
                    s.thread(o,x,y,z,xx,yy,zz,.136*power,.153*power,c,c);
                    x=xx;y=yy;z=zz;
                }
            }
        }
        o.select(3,2,age);shaft(o,s,sun,head,near*1.28,far*1.28,alpha(-1,power),true);
        if(age<.257){
            o.select(9,2,age);
            double pulse=gate(age,0.,.025)*(1.-gate(age,.107,.254));
            mote(o,s,head,(far+.55)*1.46,pulse);
        }
        o.select(2,2,age);
        mote(o,s,sun,(.44+.19*sin(min(1,age)*PI))*power,power);
        if(frame>=350)mote(o,s,ALTAR,.65*power,power);
    }
    private static void shock(InkMesh o,double t,boolean water){
        if(t<0||t>1.81)return;
        for(int j=0;j<(water?4:2);j++){
            double a=water?t:t-.065*j;if(a<0)continue;
            double r=(water?7.3:7.)*(1-exp(-(water?2.3:3.9)*a))-(water?.35*j:0);
            double opacity=(1-gate(a,water?.53:.49,water?1.78:.99))*(1-.15*j);
            if(r<.12||opacity<=0)continue;
            int c=alpha(-1,opacity);double w=j==0?.236:.157;
            o.select(4,water?0:1,a);
            for(int i=0;i<112;i++){
                for(int k=0;k<4;k++){
                    double u=(i+(k==1||k==2?1.:0.))/112.,v=k>=2?1:0,ang=u*TAU;
                    double radius=r+(2*v-1)*w+(water?.067*sin(7*ang+a*8+j):0);
                    double y=.08+(water?.054*sin(ang*8+j):0);
                    o.vertex(radius*cos(ang),y,radius*sin(ang),u,v,c);
                }
            }
        }
    }
}
