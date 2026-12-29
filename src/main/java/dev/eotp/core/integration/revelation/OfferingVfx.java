package dev.eotp.core.integration.revelation;

import dev.eotp.core.client.fx.InkMesh;
import static dev.eotp.core.client.fx.InkMesh.*;
import static java.lang.Math.*;

/**
 * Altar-local geometry, in blocks. A frame is a pure function of the server start
 * tick, offering mask and camera basis. There is no particle list to replay or tick.
 * The same paths feed the depth and colour passes, including the instant of impact.
 */
final class OfferingVfx implements StormflashWave.Sink {
    static final int MIST=0, GLINT=1, CRYSTAL=2, SILK=3, CURRENT=4, SPHERE=5, WAVE=6, RAY=7, RING=8, CROWN=9, JOINT=10;
    private static final int SNOW=0xd3faff, HONEY=0xffc358, JADE=0x25ffa4, RED=0xff2446,
            BLUE=0x3479ff, ICE=0x60efff, LILAC=0xaf80ff;
    private static final int[] HOLIDAY={RED,JADE,HONEY,SNOW};
    private static final double[] STRIKES={2.81,3.73,4.64,5.40,5.91,6.24,6.36};
    private final StormflashWave wave=new StormflashWave();
    private final float[] phase=new float[9];
    private InkMesh out;
    private double t,rx,ry,rz,ux,uy,uz,nx,ny,nz;
    private int[][] ring;
    private int occupied;
    private boolean far, depth;

    static double resultSize(boolean holiday,double time) {
        return holiday ? gate(time,7.34,8.70) : time>=6.24 ? 1 : 0;
    }
    static double opacity(boolean holiday,double time) {
        if(holiday)return FestiveAltarEffect.sealOpacity(time);
        return gate(time,0,.35)*(1-gate(time,7.72,8.40));
    }
    static double sphereHeight(double time) {
        return 2.62 + 4.78*gate(time,.4,2.95) + .16*sin(time*4)*gate(time,.4,2.3)*(1-gate(time,5.3,6.1))
                -4.9*pow(gate(time,5.03,6.24),2.6);
    }

    void frame(InkMesh target,boolean holiday,double seconds,int[][] pedestals,int mask,boolean distant,
               boolean cover,double rightX,double rightY,double rightZ,double upX,double upY,double upZ) {
        if(!(seconds>=0 && seconds<(holiday?10.2:8.4)))return;
        out=target; t=seconds; ring=pedestals; occupied=mask; far=distant; depth=cover;
        rx=rightX; ry=rightY; rz=rightZ; ux=upX; uy=upY; uz=upZ;
        nx=ry*uz-rz*uy; ny=rz*ux-rx*uz; nz=rx*uy-ry*ux;
        try {
            if(holiday)solstice(); else fulmination();
        } finally {out=null;ring=null;}
    }

    @Override public void vertex(float x,float y,float z,int color) {
        out.vertex(x,y,z,.5,.5,color);
    }
    private static double pulse(double time,double start,double rise,double end,double decay){
        return gate(time,start,start+rise)*(1-gate(time,end-decay,end));
    }
    private void quad(int brush,int variant,double x,double y,double z,double dx,double dy,double dz,
                      double hx,double hy,double hz,int argb){
        out.select(brush,variant,t);
        out.vertex(x-dx+hx,y-dy+hy,z-dz+hz,0,0,argb);
        out.vertex(x+dx+hx,y+dy+hy,z+dz+hz,1,0,argb);
        out.vertex(x+dx-hx,y+dy-hy,z+dz-hz,1,1,argb);
        out.vertex(x-dx-hx,y-dy-hy,z-dz-hz,0,1,argb);
    }
    private void sprite(int brush,double x,double y,double z,double w,double h,double roll,int color,double k) {
        if(k<.004||w<.001||h<.001)return;
        double c=cos(roll),s=sin(roll);
        quad(brush,0,x,y,z,w*(rx*c+ux*s),w*(ry*c+uy*s),w*(rz*c+uz*s),
                h*(ux*c-rx*s),h*(uy*c-ry*s),h*(uz*c-rz*s),alpha(color,k));
    }
    private void light(double x,double y,double z,double r,int color,double a) {
        sprite(MIST,x,y,z,r,r,0,color,a);
    }
    private void ripple(double y,double r,double k,int rgb) {
        if(k>.003 && r>.01)quad(RING,0,0,y,0,r,0,0,0,0,r,alpha(rgb,k));
    }

    // Join strips in world space, then evaluate the core, gold piping or corona across their width.
    private void strip(int brush,int variant,double ax,double ay,double az,double bx,double by,double bz,
                       double w0,double w1,double u0,double u1,int ca,int cb){
        double dx=bx-ax,dy=by-ay,dz=bz-az;
        double x=dy*nz-dz*ny,y=dz*nx-dx*nz,z=dx*ny-dy*nx;
        double length=sqrt(x*x+y*y+z*z);
        if(length<1.e-7)return;
        x/=length;y/=length;z/=length;
        double extend=brush==CURRENT?min(.21,.15*min(w0,w1)/length):min(.043,.036*min(w0,w1)/length);
        ax-=dx*extend;ay-=dy*extend;az-=dz*extend;
        bx+=dx*extend;by+=dy*extend;bz+=dz*extend;
        out.select(brush,variant,t);
        out.vertex(ax-x*w0,ay-y*w0,az-z*w0,u0,0,ca);
        out.vertex(ax+x*w0,ay+y*w0,az+z*w0,u0,1,ca);
        out.vertex(bx+x*w1,by+y*w1,bz+z*w1,u1,1,cb);
        out.vertex(bx-x*w1,by-y*w1,bz-z*w1,u1,0,cb);
    }

    private void solstice(){
        double radiance=pulse(t,.12,.92,9.89,1.43);
        double fold=gate(t,5.47,7.43);
        if(!depth){
            ripple(.055,4.56*gate(t,.21,1.92),pulse(t,.21,.3,2.09,.55),SNOW);
            snow();
            for(int i=0;i<8;i++)if((occupied&(1<<i))!=0){
                double x=ring[i][0],z=ring[i][1],a=atan2(z,x);
                double k=pulse(t,.13,.43,3.16,.75);
                light(x,1.21,z,.77,HOLIDAY[i%3],k*.9);
                for(int j=0;j<(far?5:11);j++){
                    double u=(t-.22-j*.12)/1.71;
                    if(u<=0||u>=1)continue;
                    double h=a+.83*sin(PI*u)+.34*u,d=hypot(x,z)*(1-u);
                    double q=.06+.11*seed(i*711+j);
                    sprite(GLINT,cos(h)*d,1.18+1.40*u+.71*sin(PI*u),sin(h)*d,q,q,.23*t,HONEY,sin(PI*u));
                }
            }
            light(0,3.26,0,3.78,JADE,.24*radiance);
        }
        // Two spool-shaped silk strips sweep upward in opposite colours and tie over the gift.
        if(t>.42 && t<7.69){
            garland(0,fold);garland(1,fold);
        }
        if(depth)return;
        double height=6.37-3.85*fold;
        double k=pulse(t,3.02,.68,7.68,.36);

        light(0,height,0,1.79,HONEY,k*(.31+.095*sin(5*t)));
        if(t>4.05 && t<7.84){
            double crest=pulse(t,4.05,.65,7.68,.42);
            double r=1.11+.66*gate(t,4.3,5.58)-1.24*fold;
            sprite(CRYSTAL,0,height-.04,0,r,r,-.37*t,SNOW,crest*.51);
            for(int i=0;i<6;i++){
                double a=i*TAU/6.+t*.37;
                double d=r*1.02;
                sprite(GLINT,rx*cos(a)*d+ux*sin(a)*d,height+ry*cos(a)*d+uy*sin(a)*d,
                        rz*cos(a)*d+uz*sin(a)*d,.22,.22,a,HONEY,crest);
            }
        }
        sprite(CROWN,0,height,0,.83,.83,.08*sin(t*2),0xffefd1,k);
        // Fast outward notes, then the slow weight of the last few snow crystals.
        if(t>7.19){
            double age=t-7.28,flash=exp(-abs(age-.12)*6.7);
            light(0,2.5,0,2.77,HONEY,flash);
            sprite(GLINT,0,2.5,0,3.8,1.96,0,0xfffbdf,flash);
            ripple(.078,.28+4.51*(1-pow(1-unit(age/.95),2)),pulse(age,0,.09,1.06,.65),HONEY);
            burst(age,true);
            present();
        }
    }

    private void snow(){
        for(int i=0;i<85;i+=far?3:1){
            FestiveAltarEffect.sample(i,t,phase);
            double s=phase[6];if(s<.01)continue;
            double r=(.044+.12*seed(i*7+55)+(i%9==0?.137:0))*(.67+.33*s);
            sprite(i%4==1?GLINT:CRYSTAL,phase[0],phase[1],phase[2],r,r,
                    toRadians(phase[5]),i%4==1?HONEY:SNOW,s);
        }
        for(int i=0;i<(far?23:98);i++){
            double u=(t-seed(i+55)*5.8-.38)/3.92;
            if(u<=0||u>=1)continue;
            double a=seed(7*i)*TAU+u*1.13;
            double d=.88+3.32*sqrt(seed(i*77+15)),r=.037+.136*seed(3*i+21);
            sprite(MIST,d*cos(a),.11+6.45*(1-u),d*sin(a),r,r,0,SNOW,min(1,4*sin(PI*u)));
        }
    }

    private void garland(int side,double fold) {
        double q=gate(t,.43+side*.21,4.45+side*.18),bottom=gate(t,5.31,7.57);
        double gain=pulse(t,.43,.49,7.61,.37);
        if(q<=bottom||gain<.004)return;
        int steps=far?90:180;
        double ax=0,ay=0,az=0,aw=0;
        double base=side*PI+.77*t+.9*fold;
        for(int i=0;i<=steps;i++){
            double f=i/(double)steps,u=bottom+f*(q-bottom);
            double a=base+u*(TAU*2.22)+.14*sin(14*u-3*t);
            double radius=(2.87-2.57*u+.16*cos(7*PI*u))*(1-.57*fold)+.19;
            double height=1.29+u*4.99;
            double x=cos(a)*radius,y=height*(1-fold)+2.50*fold+.16*sin(2*a+t),z=sin(a)*radius;
            double w=(.282+.12*(1-u))*(.76+.24*cos(a*2+.61*t))*min(1,21*f)*min(1,19*(1-f));
            int c=alpha(side==0?RED:JADE,gain);
            if(i>0)strip(SILK,side,ax,ay,az,x,y,z,aw,w,u*4-(q-bottom)*4/steps,u*4,c,c);
            if(!depth&&i%(far?3:6)==0&&w>.04){
                double p=.4+.59*pow(.5+.5*cos(35*u-t*5.5),3);
                double r=.117+.093*p;
                sprite(GLINT,x,y+.1,z,r,r,.12*t,0xffecb6,p*gain);
                light(x,y+.1,z,r*2.54,HONEY,p*.66*gain);
            }
            ax=x;ay=y;az=z;aw=w;
        }
        if(!depth){
            sprite(GLINT,ax,ay,az,.62,.62,.29*t,HONEY,gain);
            light(ax,ay,az,.92,side==0?RED:JADE,gain);
        }
    }

    private void present(){
        double a=pulse(t,7.54,.69,9.97,.65);
        if(a<.005)return;
        double r=.061+.47*resultSize(true,t);
        // Gift knot is attached to the top of the emerging block, not to the screen.
        double y=2.50+r,angle=.11*sin(t*5);
        for(int sign=-1;sign<=1;sign+=2){
            double x=0,h=y,z=0;
            for(int i=1;i<=24;i++){
                double u=i/24.,f=sin(u*PI);
                double d=sign*r*1.24*f,dy=r*(.38*f+.33*sin(TAU*u));
                double px=d*cos(angle),py=y+dy,pz=d*sin(angle)+r*.17*f;
                strip(SILK,0,x,h,z,px,py,pz,.146,.146,u-.04167,u,alpha(RED,a),alpha(RED,a));
                x=px;h=py;z=pz;
            }
            double last=0;
            for(int i=1;i<=8;i++){
                double next=i*r/8;
                strip(SILK,0,0,y,sign*last,0,y,sign*next,.159,.159,last,next,alpha(RED,a),alpha(RED,a));
                strip(SILK,0,0,y-2*last,sign*r,0,y-2*next,sign*r,.159,.159,last,next,alpha(RED,a),alpha(RED,a));
                last=next;
            }
        }
        sprite(GLINT,0,y+.16,0,.29,.38,0,HONEY,a);
    }

    // A broken channel network in a true, altar-local sphere. The cold field just
    // tints the air. The actual branches do not rotate with the view direction.
    private void fulmination(){
        double y=sphereHeight(t), charge=gate(t,.13,2.76);
        double pulse=0.;
        for(double strike:STRIKES)pulse+=exp(-abs(t-strike)*19.);
        double r=(.115+1.385*charge+.024*sin(t*15)+.014*sin(t*27)+.054*pulse)
                *(1.-.79*gate(t,5.86,6.245));
        double gain=pulse(t,.10,.37,6.30,.074);
        if(!depth){
            ripple(.061,4.29*gate(t,0,1.35),pulse(t,0,.28,1.48,.46),BLUE);
            light(0,2.1,0,2.34,ICE,gain*.17+pulse*.21);
        }
        if(gain>.001){
            sprite(SPHERE,0,y,0,r*1.55,r*1.55,0,0xffffff,gain);
            if(!depth){
                light(0,y,0,r*2.97,0x196cff,gain*(.237+pulse*.15));
                corona(y,r,gain,pulse);
                electrodes(y,r,gain);
            }
        }
        if(depth)return;
        // A return stroke sinks into the block. No shaft through the sky.
        if(t>6.18){
            double age=t-6.24;
            if(StormflashWave.visible(t)){out.select(WAVE,0,t);wave.draw(t,this);}
            burst(age,false);
            double crash=pulse(age,-.041,.079,.29,.24);
            if(crash>.01){
                sprite(GLINT,0,2.53,0,2.38,1.38,.08,ICE,.6*crash);
                light(0,2.44,0,2.34,0x74dcff,.51*crash);
            }
            ripple(.09,5.5*(1-pow(1-unit(age/1.04),2)),pulse(age,0,.071,1.1,.58),ICE);
            double k=pulse(age,.13,.12,1.84,.55);
            for(int i=0;i<8;i++){
                double a=i*TAU/8;
                double d=1.45+2.37*seed(81+i);
                double e=t*3.92+i*.38;
                if(e-floor(e)>.64||k<.01)continue;
                bolt(.48*cos(a),2.44+.47*sin(e),.48*sin(a),d*cos(a),.135,d*sin(a),
                        .111,k,200+i,(int)e,1,.41,false,0.,0.);
            }
            light(0,2.5,0,1.61,BLUE,k*.6);
        }
    }

    // Continuous fractional changes on coarse runs, faster restrikes on the tips.
    private static double chargeNoise(double clock,int id){
        int tick=(int)floor(clock);
        double u=gate(clock,tick+.62,tick+1.);
        return (seed(id+tick*1583)*(1.-u)+seed(id+(tick+1)*1583)*u)*2.-1.;
    }
    private void corona(double y,double r,double gain,double shock){
        double cx=.096*r*chargeNoise(t*3.1,31),cy=y+.088*r*chargeNoise(t*3.7,33),cz=.106*r*chargeNoise(t*2.9,39);
        double e=gain*(.86+.11*sin(t*34.)+.32*shock);
        double white=gate(t,5.89,6.24);
        light(cx,cy,cz,r*(.611+.21*shock),ICE,gain*(.65+white));
        sprite(JOINT,cx,cy,cz,.39*r,.39*r,0,0x85fcff,gain*.69);
        // A half-dozen transient bridges tie the forks together across the shell.
        if(!far)for(int i=0;i<6;i++){
            double f=t*3.61+seed(i+12)*9., u=f-floor(f);
            double power=pulse(u,.08,.19,.91,.29);
            if(power<.05)continue;
            int h1=i*733+7381*(int)f;
            double p=TAU*seed(h1), a=(seed(h1+31)-.5)*2.70;
            double b=p+.81+seed(h1+63)*.84, c=a+.74*(seed(h1+69)-.5);
            double u0=cos(p)*cos(a),u1=sin(a),u2=sin(p)*cos(a);
            double see=.47+.53*gate(nx*u0+ny*u1+nz*u2,-.42,.74);
            bolt(r*u0,y+r*u1,r*u2,r*cos(b)*cos(c),y+r*sin(c),r*sin(b)*cos(c),
                .065*r,power*gain*see,h1,(int)f,1.,.28*r,true,y,r);
        }
        // Ten independent destinations across the surface. Keep three different
        // time scales so the large forks can be followed while the ends dance.
        for(int i=0;i<10;i++){
            double q=t*(1.16+.34*seed(83*i+34));
            double h=(i+.5)*.199-1.+.128*chargeNoise(q,157*i);
            h=max(-.993,min(.993,h));
            double a=i*2.39996322973+.43*chargeNoise(q,559*i+18)+.16*sin(3.*t+.86*i);
            double rho=sqrt(1.-h*h),vx=rho*cos(a),vz=rho*sin(a);
            double x=r*vx,dy=r*h,z=r*vz;
            double current=(.75+.26*chargeNoise(t*4.8,231+i))*e;
            boolean primary=i%3==0;
            double width=r*(primary?.101:.077);
            // Ends on the back side of the globe are seen through the gas.
            double see=.48+.52*gate(vx*nx+h*ny+vz*nz,-.83,.48);
            int s=927*i+717;
            if(primary||(!far&&current>.39)||far&&i%2==1)
                bolt(cx,cy,cz,x,y+dy,z,width,current*see,s,(int)(5.*t+i),1.,.26*r,false,y,r);
            light(x,y+dy,z,r*(.257+.13*shock),0x2778ff,current*.53*see);
            if(primary||current>.58)
                sprite(JOINT,x,y+dy,z,r*.081,r*.084,.0,0x9eeaff,current*.93*see);
            // Surface discharges take the short arc between uneven electrodes.
            // There is no repeating closed orbit.
            if(!far||primary||i==2||i==7){
                double dir=(i%2==0?1.:-1.)*(.97+.56*seed(i+91)+.31*chargeNoise(q*1.6,33+i));
                double el=asin(h)+.68*chargeNoise(q*1.31,773+i);
                double tx=r*cos(a+dir)*cos(el),ty=r*sin(el),tz=r*sin(a+dir)*cos(el);
                bolt(x,y+dy,z,tx,y+ty,tz,width*1.08,current*see,s+908,(int)(t*6.2+i),1.,.245*r,true,y,r);
            }
            double phase=t*2.84+seed(73+i)*4.;
            if(phase-floor(phase)<.28&&current>.45&&!far){
                double u=(phase-floor(phase))/.28;
                bolt(x,y+dy,z,1.14*x+.08*r*sin(i*.477),y+dy*1.07+r*.18,1.19*z,.035*r,
                        see*current*4.*u*(1.-u),s,(int)phase,1.,r*.08,false,0.,0.);
            }
        }
        for(int i=0;i<STRIKES.length;i++){
            double age=t-STRIKES[i];
            if(age<-.18||age>.265)continue;
            double k=pulse(age,-.18,.18,.255,.255)*gain;
            double a=2.4*i+.58;
            double reach=gate(age,-.15,-.015);
            if(i>=5){
                bolt(cx,cy,cz,0,1.04,0,.216,k,674+i,(int)(t*8.),reach,.34,false,0.,0.);
            }else{
                double x=cos(a),z=sin(a);
                bolt(.85*r*x,y-r*.42,.85*r*z,x*3.52,.18,z*3.52,
                      .103,k,22+i,(int)(t*5.),reach,.68,false,0.,0.);
            }
            if(age>=0){
                light(cx,cy,cz,r*2.13,ICE,.32*k);
                sprite(GLINT,cx,cy,cz,.68*r,.32*r,.11,ICE,.87*k);
            }
        }
    }

    private void electrodes(double y,double r,double k) {
        for(int i=0;i<8;i++){
            if((occupied&(1<<i))==0)continue;
            double x=ring[i][0],z=ring[i][1],len=hypot(x,z);
            double e=t*3.52+seed(i+61)*4., a=gate(t,.13,.63);
            double gain=k*(.824+.157*chargeNoise(e*1.6,7*i));
            double dst=r*(.497+.13*chargeNoise(e*.41,i));
            light(x,1.15,z,.83,ICE,.62*gain);
            sprite(GLINT,x,1.23,z,.33,.45,.62*e,ICE,gain*.86);
            bolt(x,1.22,z,x*dst/len,y-sqrt(r*r-dst*dst),z*dst/len,
                .148,gain*a,i*71+9,(int)e,1.,(.55+.15*chargeNoise(e*.72,171*i))*min(1.,r+.36),false,0.,0.);
        }
    }

    // Binary subdivisions give large, legible elbows and very fine end splits.
    // Recursion bounded to four. Surface endpoints are reprojected before subdividing.
    private void bolt(double ax,double ay,double az,double bx,double by,double bz,
            double width,double gain,int id,int epoch,double reach,double jitter,
            boolean shell,double cy,double r){
        if(gain<.012||reach<.005)return;
        double tx=ax+(bx-ax)*reach,ty=ay+(by-ay)*reach,tz=az+(bz-az)*reach;
        int m=id+19*epoch;
        int levels=(far?2:r>0.?3:4);
        strand(ax,ay,az,tx,ty,tz,width,width*(shell?.82:.43),gain,id,m,levels,0,jitter,shell,cy,r);
    }
    private void strand(double x,double y,double z,double bx,double by,double bz,double w,double end,
                     double strength,int root,int key,int depth,int branch,double jitter,
                     boolean shell,double cy,double r){
        if(depth==0){
            int col=alpha(branch==0?0x2fb8ff:0x3476f7,strength);
            strip(CURRENT,branch,x,y,z,bx,by,bz,w,end,0.,1.,col,col);
            return;
        }
        double u=.405+.189*seed(root+3);
        double mx=x+u*(bx-x),my=y+u*(by-y),mz=z+u*(bz-z);
        double tick=t*(depth==1?10.4:depth==2?6.2:3.33);
        double j0=jitter*(shell?.84:1.);
        mx+=j0*chargeNoise(tick,root+22);
        my+=j0*chargeNoise(tick,root+47);
        mz+=j0*chargeNoise(tick,root+99);
        if(shell){
            double q=r*(.991+.014*seed(root+2))/max(.0001,sqrt(mx*mx+(my-cy)*(my-cy)+mz*mz));
            mx*=q;my=cy+(my-cy)*q;mz*=q;
        }else if(r>0.){
            double q=min(1.,r/max(.0001,sqrt(mx*mx+(my-cy)*(my-cy)+mz*mz)));
            mx*=q;my=cy+(my-cy)*q;mz*=q;
        }
        double mid=(w+end)*(.41+.19*seed(root+81));
        strand(x,y,z,mx,my,mz,w,mid,strength,root*3+1,key*3+1,depth-1,branch,jitter*.54,shell,cy,r);
        strand(mx,my,mz,bx,by,bz,mid,end,strength,root*3+2,key*3+2,depth-1,branch,jitter*.54,shell,cy,r);
        if(branch!=0||far)return;
        sprite(JOINT,mx,my,mz,mid*.32,mid*.32,0,0x76e6ff,.71*strength);
        if(depth>1 && seed(key+11)>.44){
            double k=.61+.33*seed(root+21);
            double ex=mx+(bx-mx)*.56+3.18*jitter*(seed(key+104)-.5);
            double ey=my+(by-my)*.38+3.07*jitter*(seed(key+72)-.5);
            double ez=mz+(bz-mz)*.58+2.97*jitter*(seed(key+18)-.5);
            if(r>.001){
                double norm=sqrt(ex*ex+(ey-cy)*(ey-cy)+ez*ez);
                double d=min(1.,1.05*r/max(.0001,norm));
                ex*=d;ey=cy+(ey-cy)*d;ez*=d;
            }
            strand(mx,my,mz,ex,ey,ez,.57*mid,.083*mid,k*strength,root+88,key,2,1,jitter*.47,false,cy,r);
        }
    }

    private void burst(double age,boolean holiday){
        if(age<=0)return;
        for(int i=0;i<(far?42:143);i++){
            double delay=seed(666+i)*.28;
            double u=(age-delay)/((holiday?1.60:.59)+seed(i*71+27)*(holiday?1.02:1.11));
            if(u<=0||u>=1)continue;
            double a=seed(i+500)*TAU;
            double v=1-pow(1-u,holiday?2.71:1.64);
            double d=(1.33+seed(i*541+97)*(holiday?3.39:4.58));
            double h=(.55+seed(i*73+8))*(holiday?3.35:2.18);
            double x=d*v*cos(a),y=2.5+h*(v-u*u*1.87),z=d*v*sin(a);
            if(y<.04)continue;
            double k=pulse(u,0,.05,1,.46)*gate(y,.04,.38)*(holiday?.86:1.);
            int rgb=holiday?HOLIDAY[i%4]:(i%4==0?LILAC:ICE);
            double size=(.051+.17*seed(i*49))*(holiday?.78:.8);
            if(!holiday || i%4==0){
                double f=max(0,u-.087*(1-u)),w=1-pow(1-f,holiday?2.71:1.64);
                strip(RAY,0,d*w*cos(a),2.5+h*(w-1.87*f*f),d*w*sin(a),x,y,z,
                    size*.12,size*.58,0,1,alpha(rgb,0),alpha(rgb,k));
            }
            sprite(holiday&&i%3==1?CRYSTAL:GLINT,x,y,z,size,size,4.21*u+i,rgb,k);
            if(i%3==0)light(x,y,z,2.41*size,rgb,k*.44);
        }
    }
}

