package dev.eotp.core.client.fx;

import dev.eotp.core.integration.holy.FeatherArc;
import static dev.eotp.core.client.fx.InkMesh.*;
import static java.lang.Math.*;

/** The same six polylines used by server collision. Flight, ricochet ornaments and
 * impact have separate clocks. Only a contact event can light up a star. */
public final class SpiritFlight {
    private SpiritFlight(){}
    public interface Fence { double limit(int rail); }

    public static void draw(InkMesh o,Sight s,Fence cut,double frame){
        if(frame<3||frame>=71)return;
        double reach=FeatherArc.reach(frame);
        for(int i=0;i<6;i++){
            double limit=min(cut.limit(i),i<2?395:555);
            double to=min(reach,limit),born=FeatherArc.at(to);
            double lower=max(0,FeatherArc.reach(frame-17.-2*(i%3)));
            double age=frame-born;
            if(to<.1)continue;
            if(to>lower+.1){
                double x=lower;
                o.select(0,i,frame/60);
                for(int k=0;k<FeatherArc.size(i);k++){
                    double end=min(to,FeatherArc.knot(i,k));if(end<=x)continue;
                    double y=FeatherArc.y(i,x),d=FeatherArc.depth(i,x);
                    double ey=FeatherArc.y(i,end),dz=FeatherArc.depth(i,end);
                    double a=intensity(i,x,frame),b=intensity(i,end,frame);
                    double w=(i<2?.13:i<4?.101:.084);
                    s.thread(o,d,y,x*.014,dz,ey,end*.014,w*(.67+.33*a),w*(.67+.33*b),alpha(-1,a),alpha(-1,b));
                    x=end;
                }
                for(int k=1;k<FeatherArc.size(i);k++){
                    double q=FeatherArc.knot(i,k);
                    if(q>=to||q<=lower+.05)continue;
                    double t=frame-FeatherArc.at(q);
                    double x0=FeatherArc.depth(i,q),yy=FeatherArc.y(i,q),zz=q*.014;
                    double a=intensity(i,q,frame);
                    o.select(1,i,frame/60);
                    s.tile(o,x0,yy,zz,.111,.111,0,alpha(-1,.73*a));
                    if((k+2*i)%3!=0||k<2||t>13.5)continue;
                    double roll=s.angle(FeatherArc.depth(i,q)-FeatherArc.depth(i,q-1),yy-FeatherArc.y(i,q-1),.014);
                    double r=(.10+.104*unit(t/9))*(i<3?1.16:.93);
                    o.select(3,(k+i)%3,frame/60);
                    s.tile(o,x0,yy,zz,r*(.37+.18*cos(.29*t)),r,roll-.14,alpha(-1,1.-gate(t,6,13.5)));
                }
            }
            if(age<4.5&&to>=3){
                double y=FeatherArc.y(i,to),x=FeatherArc.depth(i,to),z=to*.014;
                double tilt=s.angle(x-FeatherArc.depth(i,to-1),y-FeatherArc.y(i,to-1),.014);
                o.select(2,i,frame/60);
                s.tile(o,x,y,z,.36,.23,tilt,alpha(-1,(1.-gate(age,.25,4.5))*gate(to,0,25)));
            }
            for(int k=0;k<8;k++){
                int n=1502+i*101+k*7;
                double q=55.+(k+seed(n))*(i<2?42.:60.);
                if(q>=to)continue;
                double t=(frame-FeatherArc.at(q))/(12+21*seed(n+1));if(t>=1.)continue;
                double drift=(.37+seed(n+2)*.58)*t;
                double x=FeatherArc.depth(i,q)+cos(n)*drift,y=FeatherArc.y(i,q)+sin(n)*drift-.56*t*t;
                double z=q*.014+drift*(.25+seed(n+3));
                boolean feather=k%2==1;
                double r=(feather?.15:.055)*(.52+.9*seed(n+4))*(1.-.46*t);
                double roll=n*.235+sin(t*5.+n)*.44+t;
                o.select(feather?4:5,n&7,frame/60);
                s.tile(o,x,y,z,r,r*(feather?.56:1),roll,alpha(-1,gate(t,0,.17)*(1.-gate(t,.49,1.))));
            }
        }
    }
    private static double intensity(int i,double x,double f){
        double age=f-FeatherArc.at(x);
        return (1-gate(age,5,18.+(i%3)*2.))*(i<2?1.:.84)*gate(x+13.,0,65);
    }
    public static void hit(InkMesh o,Sight s,double f){
        if(f<0||f>=50.)return;
        double k=1-pow(1-unit((f+.8)/6.2),3);
        double a=1-gate(f,6,16);
        double x=s.nx*.062,y=s.ny*.062,z=s.nz*.062;
        if(a>0) {
            o.select(6,0,f/60);
            s.tile(o,x,y,z,2.2*k,2.2*k,-.094,alpha(-1,a));
            o.select(6,1,f/60);
            s.tile(o,x,y,z,1.3*k,1.3*k,.271,alpha(-1,.94*a));
        }
        for(int i=0;i<29;i++){
            int n=801+i*7;double t=unit((f-seed(n)*4.)/(17+seed(n+1)*29));if(t==0||t==1)continue;
            double angle=i*2.399963+seed(n+2)*.35,walk=(.46+1.55*seed(n+3))*pow(t,.48),r=(.14+.112*seed(n+4))*(1-.56*t);
            o.select(i%5==0?3:i%2==0?4:5,i%3,f/60);
            if(i%2!=0)r*=.54;
            s.tile(o,x+cos(angle)*walk,y+sin(angle)*walk-.43*t*t,z+(seed(n+5)-.47)*walk*1.3,
                   r,i%5==0?r:r*.53,angle+2*t,alpha(-1,(1.-gate(t,.51,1.))*gate(t,0,.09)));
        }
    }
}
