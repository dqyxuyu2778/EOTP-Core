package dev.eotp.core.fusion;

import static dev.eotp.core.fusion.FusionCurtain.mix;
import static java.lang.Math.*;

/** Charge ribbons for the light soul, starlit diamond and quark injectors. Local forward u=0 is the actual lens.
 * Pass vertices through the same LEQUAL/no depth write/additive brush as the existing curtains.
 * Cross sections and accents are constructed in a shared 3D coordinate frame.
 */
final class FusionSpectrum {
    private static double mod1(double a){return a-floor(a);}
    private static double smooth(double x){x=clamp(x,0.,1.);return x*x*(3-2*x);}
    private static double bounds(double u,double head,double tail){
        return smooth((head-u)*9.5)*smooth((u-tail)*8.3);
    }
    private record P(double u,double x,double y) {
        void put(FusionCurtain.Vertex out,int c,double a){out.put(u,x,y,c,a);}
        P offset(double d,double l,double h){return new P(u+d,x+l,y+h);}
    }
    private static void ribbon(FusionCurtain.Vertex out,P p,P q,double x,double y,int c,int d,double a,double b) {
        for(int side=-1;side<=1;side+=2){
            p.put(out,c,a); p.offset(0,side*x,side*y).put(out,c,0);
            q.offset(0,side*x,side*y).put(out,d,0); q.put(out,d,b);
        }
    }
    private static void thread(FusionCurtain.Vertex out,P p,P q,double w,int c,double a,double b){
        ribbon(out,p,q,0,w,c,c,a,b); ribbon(out,p,q,w,0,c,c,a,b);
    }
    // A tapered quadrilateral for the star's four points and the much shorter transverse axis.
    private static void kite(FusionCurtain.Vertex out,P p,double du,double x,double y,double w,int c,double f){
        p.offset(du,0,0).put(out,c,0);
        p.offset(0,-x*w,-y*w).put(out,c,f);
        p.offset(-du,0,0).put(out,c,0);
        p.offset(0,x*w,y*w).put(out,c,f);
    }
    private static void flash(FusionCurtain.Vertex out,P p,double r,double len,int c,double f){
        if(f<.002)return;
        for(int i=0;i<2;i++){
            double x=i==0?0:1,y=1-x;
            kite(out,p,r/len,x,y,r*.174,0xffffff,f);
            kite(out,p,r*.119/len,x,y,r*1.2,c,f);
            kite(out,p,r*.48/len,x,y,r*.64,c,f*.34);
        }
    }
    // All axes below are in block units except P.u, which is longitudinal distance / beam length.
    private static double rnd(int seed) {
        int x=seed*0x632be5ab+0x30f5d339;
        x=(x^(x>>>16))*0x7feb352d;x=(x^(x>>>15))*0x846ca68b;
        return Integer.toUnsignedLong(x^(x>>>16))*0x1.0p-32;
    }
    private static P tween(P p,P q,double t) {
        return new P(p.u+(q.u-p.u)*t,p.x+(q.x-p.x)*t,p.y+(q.y-p.y)*t);
    }
    // Dot, soft radial falloff and a curved wisp are all world-space geometry.
    private static void dot(FusionCurtain.Vertex v,P p,double r,double L,int rgb,double a) {
        if (a<.008) return;
        double k=r/L;
        v.put(p.u-k,p.x,p.y,rgb,a*.54);
        v.put(p.u,p.x,p.y+r,rgb,a);
        v.put(p.u+k,p.x,p.y,rgb,a*.72);
        v.put(p.u,p.x,p.y-r,rgb,a*.83);
        v.put(p.u,p.x-r,p.y,rgb,a*.56);
        v.put(p.u,p.x,p.y+r,rgb,a*.62);
        v.put(p.u,p.x+r,p.y,rgb,a*.86);
        v.put(p.u,p.x,p.y-r,rgb,a*.68);
        v.put(p.u-k,p.x,p.y,rgb,a*.41);
        v.put(p.u,p.x-r,p.y,rgb,a*.66);
        v.put(p.u+k,p.x,p.y,rgb,a*.46);
        v.put(p.u,p.x+r,p.y,rgb,a*.52);
    }
    private static void halo(FusionCurtain.Vertex v,P p,double radius,double L,int rgb,double a,int segs) {
        if(a<.006)return;
        for(int axis=0;axis<3;axis++){
            double lastX=0,lastY=radius,amt=a*(axis==1?.64:.92);
            for(int i=1;i<=segs;i++){
                double phi=TAU*i/segs,x=sin(phi)*radius,y=cos(phi)*radius;
                p.put(v,rgb,amt);
                if(axis==0){
                    v.put(p.u+lastX/L,p.x,p.y+lastY,rgb,0);v.put(p.u+x/L,p.x,p.y+y,rgb,0);
                } else if(axis==1){
                    v.put(p.u+lastX/L,p.x+lastY,p.y,rgb,0);v.put(p.u+x/L,p.x+y,p.y,rgb,0);
                } else {
                    v.put(p.u,p.x+lastX,p.y+lastY,rgb,0);v.put(p.u,p.x+x,p.y+y,rgb,0);
                }
                p.put(v,rgb,amt);
                lastX=x;lastY=y;
            }
        }
    }
    // Share the same two edge vertices at each joint. Independent segment normals would
    // leave dark saw-tooth seams when a tongue curls, especially in the tracking view.
    private static void tongue(FusionCurtain.Vertex out,P p,P q,double r0,double r1,
                               double prevTilt,double tilt,double L,int c0,int c1,double a,double b){
        double u0=sin(prevTilt)*r0/L,y0=cos(prevTilt)*r0;
        double u1=sin(tilt)*r1/L,y1=cos(tilt)*r1;
        for(int sign=-1;sign<=1;sign+=2){
            p.put(out,c0,a);out.put(p.u+sign*u0,p.x,p.y+sign*y0,c0,0);
            out.put(q.u+sign*u1,q.x,q.y+sign*y1,c1,0);q.put(out,c1,b);
            p.put(out,c0,.71*a);out.put(p.u,p.x+sign*r0,p.y,c0,0);
            out.put(q.u,q.x+sign*r1,q.y,c1,0);q.put(out,c1,.71*b);
        }
    }
    // The transverse profile is drawn between successive cross sections. Every edge
    // vertex is shared by its neighbours, so no light gaps appear where the band bends.
    private record Fold(P center,double dx,double dy,double w,int lower,int upper,
                        int hot,double flow,double alpha) {
        P at(double a,double b) {
            return center.offset(0,(dx*a-dy*b)*w,(dy*a+dx*b)*w);
        }
        void paint(FusionCurtain.Vertex out,int row,boolean reverse,boolean soul) {
            double edge=PROFILE[row];
            int color=edge<0?lower:upper;
            double k=abs(edge);
            if(k<.051)color=mix(hot,color,k*4.);
            if(k>.63)color=mix(color,hot,clamp((k-.63)*.39,0.,.34));
            double hueAlpha=soul?SOUL[row]:QUARK[row];
            double height=edge;
            if(soul && edge>0) height+=flow*edge*.19;
            double strength=alpha*hueAlpha;
            if(reverse){
                at(.11*height,-.67*height).put(out,color,strength*.53);
            }else{
                at(height,.118*height*height*flow).put(out,color,strength);
            }
        }
    }
    private static final double[] PROFILE={-1.64,-.93,-.81,-.58,-.22,-.05,0,.05,.24,.65,.90,1.04,1.74};
    private static final double[] SOUL={0,.10,.185,.22,.43,.78,.97,.79,.48,.37,.26,.14,0};
    private static final double[] QUARK={0,.13,.36,.31,.37,.59,.79,.56,.39,.33,.38,.15,0};
    private static double fieldAlpha(double u,double head,double tail) {
        // Respect the native outward charge front, then connect both ends to the housings.
        return smooth((u-tail)/.135)*smooth((head-u+.085*smooth((head-.90)*10.))/.085);
    }
    private static Fold cross(boolean soul,FusionStyle s,int index,double t,double u,double a){
        double ph=index*2.575;
        double env=pow(max(0.,sin(PI*u)),.76);
        double x,y,angle,width,flow;
        int upper,lower,core;
        if(soul) {
            double phase=TAU*(u*3.-1.67*t-.248*index);
            double lobes=.5+.5*cos(phase);
            double crest=pow(lobes,3);
            double swell=sin(7.4*u-t*3.1+ph);
            double q=10.25*u-4.18*t+ph;
            double pulse=.5+.5*cos(q*1.3);
            x=.215*env*cos(q-1.015);
            y=env*(.155*swell-.032+.069*cos(phase-1.3)+.036*sin(2.*q+.71));
            angle=.72*sin(q-.63)+.29*cos(phase*.67+2.5);
            width=.032+env*(.134+.136*lobes+.029*sin(q+.82));
            flow=.69*sin(phase+.47)+.23*cos(3.12*q);
            upper=mix(0x6847f0,s.primary(),pulse);
            lower=mix(0x4130ca,s.shadow(),.27+.63*lobes);
            core=mix(s.primary(),s.highlight(),.3+.55*crest);
            a*=.74+.22*crest;
        } else {
            double q=8.8*u-t*3.6+ph;
            double curl=TAU*(2*u-1.13*t-.39*index);
            double crest=.5+.5*cos(curl);
            double surge=crest*crest;
            x=env*(.12*cos(q+.57)+.063*sin(curl*1.62));
            y=env*(.17*sin(q)+.048*sin(1.53*curl+.74)+.051*cos(q*.53));
            double pass=t*1.13+.39*index;
            int seed=(int)floor(pass-2*u+.5);
            double travel=(pass-seed)*.5;
            double phase=mod1(travel*2.15+.087*sin(TAU*rnd(seed*5323+index*213)));
            double squeeze=exp(-pow((phase-.467)*8.5,2.))*surge;
            width=.035+env*(.126+.159*surge+.027*sin(q+1.2))*(1.-.56*squeeze);
            angle=.8*cos(q+.44)+.55*sin(curl-.21);
            flow=sin(curl+.31);
            upper=mix(0x11bacc,s.highlight(),surge);
            lower=mix(0x01b658,s.secondary(),.37+.41*crest);
            core=mix(s.primary(),0xc7ffbf,.36+.38*surge);
            a*=.67+.23*surge;
        }
        // Finish at the core's centre without cutting the luminous edge off square.
        double close=smooth((1.-u)*11.);
        return new Fold(new P(u,x,y),sin(angle),cos(angle),width*(.027+.973*sqrt(close)),
                        lower,upper,core,flow,a*(.67+.33*close));
    }
    private static void seam(FusionCurtain.Vertex out,P p,P q,double a,double b,double r,int c,int d) {
        for(int n=0;n<2;n++){
            double w=n==0?r:0,h=n==0?0:r;
            for(int sign=-1;sign<=1;sign+=2){
                p.put(out,c,a);out.put(p.u,p.x+w*sign,p.y+h*sign,c,0);
                out.put(q.u,q.x+w*sign,q.y+h*sign,d,0);q.put(out,d,b);
            }
        }
    }
    private static void hem(FusionCurtain.Vertex out,Fold p,Fold q,boolean soul,double u,double t,int i,int side) {
        double v=side>0?.905:-.813;
        double phi=TAU*((soul?3:2)*u-(soul?1.67:1.13)*t-i*(soul?.248:.39));
        double pulse=pow(.5+.5*cos(phi+.51*side),3.);
        int c=side>0?p.upper:p.lower,d=side>0?q.upper:q.lower;
        double alpha=.42+.43*pulse;
        if(soul && side<0)alpha*=.43;
        seam(out,p.at(v,0),q.at(v,0),p.alpha*alpha,q.alpha*alpha,.018,c,d);
    }
    private static void band(FusionCurtain.Vertex out,FusionStyle s,int i,double t,double head,double tail,
                             double a,int steps,boolean soul) {
        int count=steps>20?56:steps>12?32:19;
        double start=max(tail,0),end=min(1.,head);
        if(end-start<.001)return;
        Fold prev=null;
        for(int n=0;n<=count;n++){
            double u=start+(end-start)*n/count;
            Fold q=cross(soul,s,i,t,u,a*fieldAlpha(u,head,tail));
            if(prev!=null) {
                for(int dim=0;dim<2;dim++){
                    int inc=(dim>0||steps<=12)?2:1;
                    for(int r=inc;r<PROFILE.length;r+=inc){
                        prev.paint(out,r-inc,dim==1,soul);q.paint(out,r-inc,dim==1,soul);
                        q.paint(out,r,dim==1,soul);prev.paint(out,r,dim==1,soul);
                    }
                }
                if(steps>12) {
                    hem(out,prev,q,soul,u,t,i,1);
                    hem(out,prev,q,soul,u,t,i,-1);
                }
            }
            prev=q;
        }
    }
    private static void souls(FusionCurtain.Vertex out,FusionStyle s,int i,double t,double head,double tail,
                              double a,int steps,double L) {
        band(out,s,i,t,head,tail,a,steps,true);
        double beat=t*1.67+i*.248;
        for(int j=0;j<3;j++){
            double u=(mod1(beat)+j)/3.;
            double alpha=a*fieldAlpha(u,head,tail)*smooth(u*8)*smooth((1.-u)*8);
            if(alpha<.005) continue;
            int seed=(int)floor(beat)-j;
            double ph=TAU*rnd(seed+i*17);
            Fold fold=cross(true,s,i,t,u,alpha);
            int body=mix(fold.upper,0x4aeaff,.28);
            int hot=mix(body,s.highlight(),.58);
            P anchor=fold.at(.18,0.);
            halo(out,anchor,.16,L,body,.37*alpha,8);
            double len=.83+.10*sin(ph+4.7*t);
            int flames=steps>20?3:steps>12?2:1, samples=steps>20?16:10;
            for(int m=0;m<flames;m++) {
                double phase=ph+1.77*m;
                double amp=(m==0?.356:m==1?.26:-.24);
                double run=min(.227,len*(m==0?1.43:m==1?.89:1.10)/L);
                double gain=(m==0?.76:m==1?.63:.50)*alpha;
                double at=m==0?.31:m==1?.21:-.19;
                P prev=null;
                double f0=0,r0=0,tilt0=0;int c0=0;
                for(int k=0;k<=samples;k++){
                    double h=(double)k/samples, w=sin(h*PI);
                    double p=u-h*run;
                    if(p<0)break;
                    double flicker=sin(6.05*h-5.4*t+phase);
                    double reach=amp*(.93+.19*cos(phase+2.8*t))*smooth(h*1.12);
                    double lift=reach+(.053*flicker+.052*signum(amp))*w;
                    double dx=.073*sin(5.4*h-4.4*t+phase)*w;
                    Fold base=cross(true,s,i,t,p,alpha);
                    P v=base.at(at*(1.-h),0).offset(0,dx+lift*.26*fold.dx,lift);
                    double follow=.92-.46*smooth(h*2.);
                    v=new P(v.u,v.x*follow+(1.-follow)*(fold.center.x+dx),
                         v.y*follow+(1.-follow)*(fold.center.y+lift+.096*sin(7.1*h-4.2*t+phase)*h));
                    int color=mix(m==2?body:hot,m==2?0x2746ce:fold.upper,smooth(h));
                    double f=gain*smooth(5*h)*(1-h*h)*smooth(4*(1.-h))*smooth(11*p);
                    double radius=(m==0?.154:m==2?.091:.075)*(.43+1.13*w)*(1.-h);
                    double tilt=.24*signum(amp)+.26*sin(h*PI)+.15*flicker;
                    if(prev!=null)tongue(out,prev,v,r0,radius,tilt0,tilt,L,c0,color,f0,f);
                    prev=v;f0=f;r0=radius;c0=color;tilt0=tilt;
                }
            }
            int sparks=steps>20?16:steps>12?7:3;
            for(int n=0;n<sparks;n++){
                int r=seed*337+n*7;
                double h=mod1(.8*t+rnd(r));
                double p=u-h*min(.235,1.08/L)*(.22+.78*rnd(r+1));
                if(p<=0)continue;
                double theta=TAU*rnd(r+2)+h;
                Fold base=cross(true,s,i,t,p,alpha);
                P v=base.at(.42+.74*rnd(r+5),.49*cos(theta))
                    .offset(0,.18*h*sin(theta),(.12+.36*rnd(r+4))*h);
                double f=alpha*sin(PI*h)*smooth(p*12);
                dot(out,v,(.009+.012*rnd(r+3))*(1.-.42*h),L,mix(hot,body,h),f);
            }
        }
    }
    private static void prism(FusionCurtain.Vertex out,FusionStyle s,int i,double t,double head,double tail,double a,int steps,double len){
        double phase=.49*t+.216*i;
        double stop=min(1,head);
        double intensity=a*bounds(.002,head,tail);
        P p0=new P(0,0,0),p1=new P(stop,0,0),p2=new P(stop*.82,0,0);
        thread(out,p0,p2,.091,s.primary(),.39*intensity,.46*intensity);
        thread(out,p2,p1,.091,s.primary(),.46*intensity,0);
        thread(out,p0,p2,.022,s.highlight(),.9*intensity,.94*intensity);
        thread(out,p2,p1,.022,s.highlight(),.94*intensity,0);
        int pieces=steps>20?4:3;
        for(int m=0;m<pieces;m++){
            double mid=mod1(phase+m/(double)pieces);
            double f=bounds(mid,head,tail)*a*smooth(mid*10)*smooth((1-mid)*8);
            if(f<.001)continue;
            double a0=.88*t+.75*i+mid*1.12;
            double r=(.15+.082*sin(mid*PI))*(.74+.25*sin(t*3+mid*10));
            P l=new P(max(0,mid-.097),0,0),e=new P(min(stop,mid+.097),0,0),prev=null;
            for(int j=0;j<=4;j++){
                double theta=TAU*j/4+a0;
                P q=new P(mid,r*cos(theta),r*sin(theta));
                int color=j%2==0?s.primary():s.secondary();
                if(j>0){
                    l.put(out,s.highlight(),.06*f);q.put(out,color,.15*f);
                    e.put(out,s.secondary(),.025*f);prev.put(out,s.primary(),.16*f);
                    thread(out,q,prev,.016,s.primary(),f*.57,f*.69);
                    thread(out,l,q,.014,color,f*.18,f*.96);
                    thread(out,q,e,.018,s.highlight(),f*.85,f*.22);
                }
                prev=q;
            }
            flash(out,new P(mid,0,0),.103+.125*pow(.5+.5*cos(PI*mid*7),3),len,s.secondary(),f*.91);
        }
        if(steps>12)for(int j=0;j<7;j++){
            double u=mod1(t*.213+j*.618),d=sin(u*PI),v=TAU*j*.19+t*.63;
            P q=new P(u,.355*d*cos(v),.343*d*sin(v));
            double f=bounds(u,head,tail)*a*pow(.5+.5*sin(t*4+j*1.67),3)*d;
            flash(out,q,.055+.07*d,len,s.highlight(),f);
        }
    }
    private static int chargeColor(int n){
        return switch(n){
            case 0 -> 0x9bff3a;
            case 1 -> 0x1defff;
            default -> 0xf78bff;
        };
    }
    private static void cloud(FusionCurtain.Vertex out,FusionStyle s,int i,double t,double head,double tail,
                              double a,int steps,double L) {
        band(out,s,i,t,head,tail,a,steps,false);
        double beat=t*1.13+i*.39;
        for(int j=0;j<2;j++){
            int seed=(int)floor(beat)-j;
            double u=(mod1(beat)+j)*.5;
            double alpha=a*fieldAlpha(u,head,tail)*smooth(u*9)*smooth((1.-u)*9);
            if(alpha<.005)continue;
            int salt=seed*5323+i*213;
            double ph=TAU*rnd(salt);
            double pulse=mod1(u*2.15+.087*sin(ph));
            double contract=smooth((pulse-.18)/.26)*(1.-smooth((pulse-.48)/.23));
            double blast=smooth((pulse-.41)/.12)*(1.-smooth((pulse-.56)/.39));
            double burst=exp(-pow((pulse-.467)*17.,2));
            double phase=ph+u*13.95+.32*cos(u*19);
            double scale=.51+.49*sin(PI*u);
            double radius=(.232-.187*contract+.028*blast)*scale;
            double cloud=(.288-.108*contract+.241*blast)*scale;
            Fold form=cross(false,s,i,t,u,alpha);
            P center=form.center;
            if(burst>.02){
                halo(out,center,.26,L,0x56ffb5,.31*burst*alpha,10);
                flash(out,center,.144,L,s.highlight(),burst*alpha*.52);
            }
            for(int n=0;n<3;n++) {
                double angle=phase+n*TAU/3.+.31*sin(1.26*phase+n*2.3);
                double r=radius*(1+.13*sin(phase+n*2.41));
                int color=chargeColor(n);
                double side=cos(angle)*.67*r, lift=sin(angle)*r, fwd=.49*r*cos(angle+phase*.28);
                P p=center.offset(fwd/L,side*form.dy+lift*form.dx,lift*form.dy-side*form.dx);
                halo(out,p,.143,L,color,alpha*(.46-.22*contract),8);
                halo(out,p,.059,L,color,alpha*(.90-.29*contract),7);
                dot(out,p,.030,L,mix(color,0xffffff,.64),alpha);
                int arcs=steps>20?7:4;
                P prev=center;
                for(int k=1;k<=arcs;k++) {
                    double h=(double)k/arcs;
                    P next=tween(center,p,h).offset(0,.033*sin(PI*h)*sin(angle),.027*sin(PI*h)*cos(angle));
                    seam(out,prev,next,.55*alpha,.51*alpha,.016,color,color);
                    prev=next;
                }
                // Pull a coloured strand out of the same band. It travels with its knot.
                int lines=steps>20?12:steps>12?7:4;
                prev=p;
                for(int k=1;k<=lines;k++){
                    double h=(double)k/lines, q=u-h*min(.275,1.34/L);
                    if(q<=0)break;
                    double curve=angle-h*(1.68+.48*cos(phase));
                    Fold track=cross(false,s,i,t,q,alpha);
                    P next=track.at((1.-h)*1.17*sin(curve)+.22*h*cos(curve),.74*cos(curve)*(1-h));
                    if(h<.26)next=tween(p,next,smooth(h/.26));
                    double f=(1.-h)*alpha*smooth(q*10.)*(1.-.35*contract);
                    seam(out,prev,next,.56*f,.51*f,.018-.009*h,color,color);
                    prev=next;
                }
            }
            int motes=steps>20?66:steps>12?31:12;
            for(int k=0;k<motes;k++){
                int id=k*13+salt;
                double life=mod1(u*(1.77+1.88*rnd(id+3))+rnd(id));
                double angle=TAU*rnd(id+1)+.42*phase+life;
                double r=cloud*(.24+.82*sqrt(rnd(id+2))+.11*sin(3*angle+phase));
                double c=(2.*rnd(id+8)-1.), z=sqrt(max(0.,1.-c*c));
                double x=z*r*cos(angle),y=z*r*sin(angle);
                double v=u+(c*r*1.22-.17*life)/L;
                if(v<0||v>min(head,1.))continue;
                Fold local=cross(false,s,i,t,v,alpha);
                P m=local.center.offset(0,x,y);
                int rgb=k%5<2?s.primary():chargeColor(k%3);
                double f=alpha*(.49+.37*rnd(id+6)+.13*blast)*sin(PI*life)*smooth(v*12)*smooth((1.-v)*12);
                dot(out,m,.006+.011*rnd(id+9),L,rgb,f);
                if(steps>20&&k%4==0){
                    double d=.075+.16*blast;
                    seam(out,m,m.offset((-d*c*r-.018)/L,-x*d,-y*d),.47*f,0,.006,rgb,rgb);
                }
            }
        }
    }
    static void draw(FusionCurtain.Vertex out,FusionStyle s,int i,double t,double head,double tail,double a,int steps,double length){
        if(head<=0||a<=0||length<.05)return;
        switch(s.mode()){
            case SPECTRAL -> souls(out,s,i,t,head,tail,a,steps,length);
            case PRISM -> prism(out,s,i,t,head,tail,a,steps,length);
            case COLOUR_TRIPLET -> cloud(out,s,i,t,head,tail,a,steps,length);
            default -> FusionCurtain.draw(out,s,i,t,head,tail,a,steps);
        }
    }
}
