package dev.eotp.core.integration.voidschool;

import static java.lang.Math.*;

/** Stroke generator for the approved R12 take. Units at the call site are local brush units.
 * Only the final vertices are transformed into the spell's world basis. */
final class FuriosoPens {
    final float[] values=new float[16+128*12], next=new float[values.length];
    boolean depth;
    private static final double COS=cos(toRadians(7)), SIN=sin(toRadians(7)), TAN=SIN/COS;
    private final double[] line=new double[128*12], side=new double[128*2];
    private final double[] coord=new double[128*2*3], work=new double[4*3];
    private final int[] rgba=new int[128];
    private FuriosoInk.Sink sink;
    private double cx,cy,zoom,edge;
    private int material;
    private static final int INK=tint(.009,.004,.023,1);
    private static final double[] SLOPE={1.05,.76,.85,.81,1.20,.82,1.04,.87};
    private static final double[] SPIKE={.24,.16,.12,.18,.16,.21,.12,.14};
    private static final double[] JETS={.11,-.25,.19,.85, -.01,-.06,.096,.72, .2,.17,.14,.78,
            .32,.38,.19,.60, .37,-.43,.078,.83, .07,.39,.13,.57};

    void begin(FuriosoInk.Sink destination,float[] l,float[] r,float t,float shear,boolean mask){
        sink=destination;material=-1;edge=shear;depth=mask;
        cx=FuriosoInk.mix(l[0],r[0],t);cy=FuriosoInk.mix(l[1],r[1],t);
        zoom=1./FuriosoInk.mix(l[2],r[2],t);
    }
    void end(){sink=null;}
    private static double sat(double x){return max(0.,min(1.,x));}
    private static int channel(double x){return (int)round(sqrt(max(0.,min(4.,x)))*127.5);}
    private static int tint(double r,double g,double b,double a){
        return (int)round(sat(a)*255)<<24 | channel(r)<<16 | channel(g)<<8 | channel(b);
    }
    private static int alpha(int c,double opacity){return (c&0xffffff)|((int)round(sat(opacity)*255)<<24);}
    private int pigment(int p,double gain,double opacity){
        return tint(values[p]*gain,values[p+1]*gain,values[p+2]*gain,opacity);
    }
    private int shine(int p,double k,double opacity){
        return tint(pow(values[p]+.001,.53)*1.07*k,pow(values[p+1]+.001,.53)*1.15*k,
                pow(values[p+2]+.001,.53)*1.19*k,opacity);
    }
    private static int half(double d){return Float.floatToFloat16((float)d)&65535;}
    private void bind(int mat){if(mat!=material){material=mat;sink.material(mat);}}
    private void vertex(double x,double y,double z,int c,double u,double v,int type,double a,double b,double d,double dx){
        double up=(cy-y)*zoom;
        double h=up*COS+z*SIN;
        double depth0=z*COS-up*SIN;
        double stratum=max(-21.,min(21.,depth0*(depth0<0?.69:.66)));
        sink.vertex((float)((x-cx)*zoom/16.),(float)((h+(stratum-depth0)*TAN)/16.),
                (float)((stratum+dx*zoom*edge*.5)/16.),c,(float)sat(u),(float)sat(v),
                depth?type+16:type,half(a),half(b),half(d));
    }
    private void pt(int index,double x,double y,double z){
        int p=index*3; work[p]=x;work[p+1]=y;work[p+2]=z;
    }
    private void quad(int c,int type,double a,double b,double d){
        if((c>>>24)<2 || depth&&(type!=0||(c>>>24)<243))return;
        bind(0);
        for(int i=0;i<4;i++){
            int j=i*3;
            vertex(work[j],work[j+1],work[j+2],c,(i==1||i==2)?1:0,i<2?0:1,
                type,a,b,d,type==0?0:work[j]-work[(j+6)%12]);
        }
    }
    private void flat(int c){quad(c,0,0,0,0);}
    private void card(double x,double y,double z,double w,double h,int col,int type,
                      double a,double b,double d,double rotation) {
        if(depth)return;
        double c=.5*cos(toRadians(rotation)),s=.5*sin(toRadians(rotation));
        pt(0,x-w*c+h*s,y-w*s-h*c,z);pt(1,x+w*c+h*s,y+w*s-h*c,z);
        pt(2,x+w*c-h*s,y+w*s+h*c,z);pt(3,x-w*c-h*s,y-w*s+h*c,z);
        quad(col,type,a,b,d);
    }
    private void vapor(double x,double y,double z,double size,double seed,double time,double strength,double angle){
        if(strength<.016)return;
        card(x,y,z,size*1.8,size*1.45,alpha(INK,strength),8,angle*.017+.21*time,time,seed,angle);
    }
    private void thorn(double x,double y,double z,double deg,double len,double half,int color) {
        double c=cos(toRadians(deg)),s=sin(toRadians(deg));
        pt(0,x-.3*len*c,y-.3*len*s,z);pt(1,x-s*half,y+c*half,z);
        pt(2,x+c*len,y+s*len,z);pt(3,x+s*half,y-c*half,z);
        flat(color);
    }
    private void streak(){
        var a=values;
        double dx=a[3]-a[0],dy=a[4]-a[1],len=hypot(dx,dy);
        if(len<.01)return;
        double nx=-dy*a[6]/len,ny=dx*a[6]/len;
        double x=a[0]+dx*a[13],y=a[1]+dy*a[13],z=a[2]+(a[5]-a[2])*a[13];
        int col=pigment(7,1,a[10]);
        if(a[11]==.02f && a[12]==.02f){
            pt(0,a[0],a[1],a[2]);pt(1,x+nx,y+ny,z);
            pt(2,a[3],a[4],a[5]);pt(3,x-nx,y-ny,z);flat(col);
        }else{
            pt(0,a[0]-a[11]*nx,a[1]-a[11]*ny,a[2]);pt(1,x-nx,y-ny,z);
            pt(2,x+nx,y+ny,z);pt(3,a[0]+a[11]*nx,a[1]+a[11]*ny,a[2]);flat(col);
            pt(0,x-nx,y-ny,z);pt(1,a[3]-a[12]*nx,a[4]-a[12]*ny,a[5]);
            pt(2,a[3]+a[12]*nx,a[4]+a[12]*ny,a[5]);pt(3,x+nx,y+ny,z);flat(col);
        }
    }
    private void seal(int materialId){
        if(depth)return;
        var p=values; double angle=toRadians(p[6]*.63);
        bind(materialId+1);
        for(int i=0;i<4;i++){
            int u=i==1||i==2?1:0,v=i<2?0:1;
            double dx=(u-.5)*p[3],dz=(v-.5)*p[3];
            float x=(float)(p[0]+dx*cos(angle)-dz*sin(angle)),z=(float)(p[2]+dz*cos(angle)+dx*sin(angle));
            sink.vertex(x/16,max(.08f,p[1]+p[4])/16,z/16,tint(1.43,1.23,1.51,p[5]),u,v,1,half(.89),0,0);
        }
    }
    void paint(FuriosoInk.Brush b){
        var c=b.config();var p=values;
        switch(b.type()){
            case CARD -> card(p[0],p[1],p[2],p[3],p[4],pigment(5,1,p[8]),c[0],p[9],p[10],p[11],p[12]);
            case TIP -> {for(int i=0;i<12;i++)work[i]=p[i];flat(pigment(12,1,p[15]));}
            case LINE -> streak();
            case THORN -> thorn(p[0],p[1],p[2],p[3],p[4],p[5],pigment(6,1,p[9]));
            case SEAL -> seal(c[0]);
            case BURST -> burst(b.noise());
            case SNOW -> snow(c[1],b.noise());
            case WIND -> wind(b.noise());
            case JET, JET_MIST -> jet(c[1],b.noise(),b.type()==FuriosoInk.Type.JET_MIST);
            case CUT -> cut(c,b.noise());
            case RIBBON -> {
                for(int i=0;i<c[2]*12;i++)line[i]=values[i];
                brush(c[2],c[1],c[0]);
            }
        }
    }

    private void burst(float[] rand) {
        var p=values;double x=p[0],y=p[1],z=p[2],s=p[3],time=p[7],a=p[8],drag=p[9],angle=p[10];
        card(x,y,z,s*4.24,s*4.24,pigment(4,1.66,.53*a),2,4.7,0,0,0);
        card(x,y,z,s*1.7,s*1.7,shine(4,1.44,.83*a),2,3.,0,0,0);
        for(int i=0;i<8;i++){
            double th=angle+45*i+10*rand[i*3]+1.45*time;
            double len=s*SLOPE[i]*max(.26,1+.16*rand[i*3+1])*((i==2||i==6)?1+drag:1);
            double width=s*SPIKE[i]*rand[i*3+2];
            thorn(x,y,z,th,len*(1.25+.21*time),width*1.56,pigment(4,1.6,a*.82));
            if(i%2==0)thorn(x,y,z,th+.56,len*(1.25+.17*time),width*.65,shine(4,1.55,a));
        }
        for(int i=0;i<7;i++){
            int k=24+i*3;
            thorn(x,y,z,angle+i*360./7+rand[k],s*(.73+rand[k+1])*((i==2||i==5)?1+.57*drag:1),
                    s*rand[k+2],tint(1.52,1.66,1.75,a));
        }
        card(x,y,z,s*.68,s*.68,tint(2.15,2.06,2.1,a),2,3,0,0,0);
    }
    private void snow(int count,float[] random){
        var p=values;
        for(int i=0,k=0;i<count;i++,k+=7){
            double a=PI*(p[10]/180.+(random[k]*2.-1.)*p[9]),s=p[7],t=sat(p[3]/(p[8]*random[k+1]));
            double dist=((1.-pow(1.-t,2.6))*random[k+2]+2)*s;
            double x=p[0]+cos(a)*dist,y=p[1]+sin(a)*dist*.75+s*(t*t*16.-11*t),z=p[2]+random[k+3];
            double size=(random[k+4]*random[k+4]*2.7+.48)*s*(t<.15?1.58:1);
            double theta=a+t*random[k+5],dx=cos(theta)*size,dy=sin(theta)*size;
            double nx=-dy*random[k+6],ny=dx*random[k+6];
            pt(0,x-dx,y-dy,z);pt(1,x+nx+.38*dx,y+ny+.38*dy,z);
            pt(2,x+1.3*dx,y+1.3*dy,z);pt(3,x-nx,y-ny,z);
            double u=sat((t-.44)/.56),alpha=1.-u*u*(3-2*u);
            flat(switch(i%5){
                case 0 -> pigment(4,1,alpha);
                case 1 -> shine(4,1.32,alpha);
                case 2 -> tint(1.24,1.35,1.54,alpha);
                case 3 -> alpha(INK,alpha);
                default -> pigment(4,1.11,alpha);
            });
        }
    }

    private void bead(int i,double x,double y,double z,double w,int c,int n){
        int p=i*12;
        line[p]=x;line[p+1]=y;line[p+2]=z;line[p+3]=w;
        line[p+7]=(c>>>24)/255.;line[p+8]=line[p+9]=line[p+10]=0;
        line[p+11]=i/(double)(n-1);
        rgba[i]=c;
    }
    private void wind(float[] r){
        var p=values;double rad=p[3],a=p[4],ft=p[5],theta=p[6],seed=p[7];
        vapor(p[0],p[1],p[2],rad*1.14,seed*.328,ft,a,theta);
        int ink=alpha(INK,a);
        if(depth&&(ink>>>24)<243)return;
        for(int k=0;k<3;k++){
            double angle=r[3*k]+toRadians(theta+k*117);
            for(int j=0;j<16;j++){
                double z=j/15.,q=angle+z*(1.05+ft*.74+r[3*k+1]);
                double steer=(sin(z*11.+seed+ft*1.55)+sin(z*4.+k*1.74))*rad*.074;
                double d=(pow(z,1.4)+.034)*rad*r[3*k+2];
                double w=rad*.063*pow(1-z,1.64)*(1.+cos(z*16+.6*k)*.62)+.024;
                bead(j,p[0]+cos(q)*d+cos(q+1.57)*steer,p[1]+sin(q)*d+sin(q+1.57)*steer,p[2],w,ink,16);
            }
            emit(16,1,0);
        }
    }
    private static double smooth(double u){u=sat(u);return u*u*(3-2*u);}
    private void jet(int count,float[] rng,boolean mist){
        var p=values;
        double t=p[4],span=p[5],h=p[6],a=p[7];
        int n=48;
        for(int i=mist?count:0;i<(mist?count+1:count);i++){
            int s=i*4;double roll=rng[2*i];
            for(int j=0;j<(mist?1:3);j++){
                int k0=mist?(int)rng[2*i+1]:0;
                for(int k=k0;k<(mist?k0+1:n);k++){
                    double u=k/47.;
                    double x=p[0]-p[3]*span*(JETS[s]*.43+u*JETS[s+3]+sin(t*.32+i*1.4)*.048);
                    double y=p[1]+h*(JETS[s+1]+.072*sin(u*4+t*.51+roll*9)+.054*sin(11*u+t*.35+roll));
                    double z=p[2]+1.3-i*.34;
                    if(mist){
                        vapor(x,y+(i%2==0?1:-1)*h*.17,z,h*.56,93.6+i,t*.053,.96*a,-12);
                        return;
                    }
                    double w=h*JETS[s+2]*pow(1.-u,1.32)*pow(max(.001,min(1.,u*10)),.54)
                            *(.88+.18*sin(18*u+.54*t)+.15*sin(33*u+.11*t));
                    double b=(u-(.13+.14*sin(i*4+t*.49)))/.165,br=exp(-b*b);
                    if(j==0)bead(k,x,y,z,w+.25,alpha(INK,a*.94),n);
                    else{
                        y+=w*((i&1)==1?.32:-.39);
                        double k1=.37+.48*br,m=i%3==1?.73:.28;
                        double light=count==6?smooth((t+1.)*.5)*smooth((102.-t)*.5):.6;
                        if(j==1)bead(k,x,y,z,w*.57,tint(p[8]*k1+.14*m,p[9]*k1+.09*m,p[10]*k1+.44*m,a*(1-u)*.94),n);
                        else bead(k,x,y,z,w*(.82*br+.063),tint(1.42,1.54,2.16,br*a*(.74+.22*light)),n);
                    }
                }
                emit(n,1,0);
            }
        }
    }

    private static double width(float[] a,int b){return max(.046,a[b+3]);}
    private void cut(int[] flags,float[] random){
        var p=values;int n=flags[1],orientation=flags[2];
        double seed=p[3],age=p[4],a=p[5];
        for(int i=0;i<n;i++){
            int u=6+max(0,i-1)*7,v=6+min(n-1,i+1)*7;
            double dx=p[v]-p[u],dy=p[v+1]-p[u+1],inv=orientation/max(1e-9,hypot(dx,dy));
            side[2*i]=-dy*inv;side[2*i+1]=dx*inv;
        }
        if(flags[3]==1 && !depth){
            for(int k=0;k<2;k++){
                for(int i=0;i<n;i++){
                    int h=6+i*7;double w=width(p,h);
                    bead(i,p[h]+side[2*i]*w*.5,p[h+1]+side[2*i+1]*w*.5,p[h+2],w*(1.8+k*.84)+1.,
                            pigment(0,1.38+k*.09,(.39-.18*k)*sat(p[h+4])*a),n);
                    line[12*i+8]=.077*age+seed;
                }
                emit(n,orientation,6);
            }
        }
        int cursor=0;
        if(!depth) {
            for(int i=0;i<flags[4];i++){
                double x0=random[cursor++],span=random[cursor++];
                boolean top=random[cursor++]!=0;
                int start=(int)random[cursor++],end=(int)random[cursor++];
                if(end-start<3)continue;
                double phase=random[cursor++],height=random[cursor++],bias=random[cursor++],thick=random[cursor++];
                int c=i%6!=0||!top ? alpha(INK,a*.8) : pigment(0,1,a*.8);
                for(int k=start;k<end;k++){
                    int h=6+7*k;
                    double progress=(k/(n-1.)-x0)/span,z=pow(max(0,sin(progress*PI)),.68),w=width(p,h);
                    double cur=1.18+height*z+.11*sin(progress*6+phase+age*.057)+((1.-sat(p[h+4]))*.64+.21)*z;
                    double shift=(w*cur+z*bias*1.2)*(top?1:-1);
                    bead(k-start,p[h]+side[2*k]*shift,p[h+1]+side[2*k+1]*shift,p[h+2],(.16+w*thick)*z,c,end-start);
                }
                emit(end-start,1,0);
            }
            for(int i=0;i<flags[5];i++){
                int k=(int)(random[cursor++]*(n-1)),h=6+7*k;
                double w=width(p,h),d=w*1.01+sin(.085*(age+seed*2)+i*1.47)*2.8+3.;
                vapor(p[h]-side[2*k]*d,p[h+1]-side[2*k+1]*d,p[h+2],min(30,1.8*w+6.),
                        seed+i*.314,age*.074,a*(.61+.34*(1.-sat(p[h+4]))),(i+.5)*75);
            }
        }
        for(int i=0;i<n;i++){
            int h=6+7*i;
            double lit=sat(p[h+4]),opacity=a*(.52+.72*max(lit,p[h+6]));
            bead(i,p[h],p[h+1],p[h+2],width(p,h)*1.47,pigment(0,1,opacity),n);
            line[i*12+8]=seed*3.11+age*.086;line[i*12+9]=lit;line[i*12+10]=p[h+5];
        }
        emit(n,orientation,7);
        if(flags[6]!=0){
            for(int j=0;j<3;j++){
                int start=(int)((.1+j*.245)*(n-1)),end=min(n,(int)(start+n*(.12+.145*random[random.length-3+j])));
                if(end-start<=2)continue;
                for(int i=start;i<end;i++){
                    int h=6+7*i;
                    double arc=sin(PI*(i-start)/(end-start-1)),w=width(p,h),offset=w*(.84+.079*sin(.11*age+j));
                    bead(i-start,p[h]+side[2*i]*offset,p[h+1]+side[2*i+1]*offset,p[h+2],
                            max(.08,.041*w)*arc,shine(0,1.22,a*sat(p[h+4])*arc),end-start);
                }
                emit(end-start,1,0);
            }
        }
    }

    private final int[] order=new int[128];
    private final int[] adjusted=new int[128];
    private void brush(int n,int orientation,int mode){
        if(depth&&mode!=7&&mode!=9&&mode!=0)return;
        for(int i=0;i<n;i++){
            int h=i*12;
            rgba[i]=tint(line[h+4],line[h+5],line[h+6],line[h+7]);
        }
        emit(n,orientation,mode);
    }
    private void emit(int n,int orientation,int mode){
        int maxAlpha=0;
        for(int i=0;i<n;i++)maxAlpha=max(maxAlpha,rgba[i]>>>24);
        if(maxAlpha<(depth?243:2))return;
        for(int i=0;i<n;i++){
            int h=i*12,l=max(0,i-1)*12,r=min(n-1,i+1)*12;
            double dx=line[r]-line[l],dy=line[r+1]-line[l+1],d=orientation*line[h+3]/max(1.e-9,hypot(dx,dy));
            int k=i*6;
            coord[k]=line[h]+dy*d;coord[k+1]=line[h+1]-dx*d;coord[k+2]=line[h+2];
            coord[k+3]=line[h]-dy*d;coord[k+4]=line[h+1]+dx*d;coord[k+5]=line[h+2];
            order[i]=i;
        }
        // The edge pair must agree on one interpolation weight. Preserve narrow turns,
        // peaks in luminance and changes of UV speed when reducing flat spans.
        int m=n;
        for(int pass=0;pass<3&&m>=7;pass++){
            int used=1;adjusted[0]=order[0];
            for(int i=1;i<m-1;i++) {
                if((i&1)==1 && linear(order[i-1],order[i],order[i+1],mode))continue;
                adjusted[used++]=order[i];
            }
            adjusted[used++]=order[m-1];
            if(used==m)break;
            System.arraycopy(adjusted,0,order,0,used);m=used;
        }
        bind(0);
        for(int i=1;i<m;i++){
            int l=order[i-1],r=order[i];
            end(l,0,mode);end(r,0,mode);end(r,1,mode);end(l,1,mode);
        }
    }
    private boolean linear(int a,int b,int c,int mode){
        double prod=0,div=0;
        for(int k=0;k<6;k++){
            double d=coord[c*6+k]-coord[a*6+k];
            div+=d*d;prod+=d*(coord[b*6+k]-coord[a*6+k]);
        }
        double t=sat(prod/max(.0001,div)),limit=(mode==7||mode==9)?.087:.145;
        for(int k=0;k<6;k++)
            if(abs(coord[a*6+k]*(1-t)+coord[c*6+k]*t-coord[b*6+k])>=(k%3==2?.2:limit))return false;
        for(int k=0;k<32;k+=8){
            int x=(rgba[a]>>>k)&255,y=(rgba[b]>>>k)&255,z=(rgba[c]>>>k)&255;
            if(abs(x+(z-x)*t-y)>=3.25)return false;
        }
        if(mode!=0)for(int k=8;k<12;k++)
            if(abs(line[a*12+k]*(1-t)+line[c*12+k]*t-line[b*12+k])>=(k==11?.006:.027))return false;
        return true;
    }
    private void end(int index,int flank,int mode) {
        int s=index*6+flank*3,h=index*12;
        double dx=coord[s]-coord[index*6+(1-flank)*3];
        vertex(coord[s],coord[s+1],coord[s+2],rgba[index],mode==0?0:line[h+11],mode==0?0:flank,
                mode,line[h+8],line[h+9],line[h+10],dx);
    }
}
