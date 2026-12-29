package dev.eotp.core.compat.essentiaarray.fx;

import java.nio.FloatBuffer;
import java.util.*;
import java.util.function.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL33C.*;
import static java.lang.Math.*;

/** Dynamic attachment layer for the second tier. All paths are in the hub's local block space. */
abstract class Vortex {
 abstract void emit();
 static final class V {
   final double x,y,z;V(double x,double y,double z){this.x=x;this.y=y;this.z=z;}
   V add(V b){return new V(x+b.x,y+b.y,z+b.z);}
   V sub(V b){return new V(x-b.x,y-b.y,z-b.z);}
   V add(double a,double b,double c){return new V(x+a,y+b,z+c);}
   V mul(double k){return new V(x*k,y*k,z*k);}
   V mix(V b,double k){return new V(x+(b.x-x)*k,y+(b.y-y)*k,z+(b.z-z)*k);}
   V cross(V b){return new V(y*b.z-z*b.y,z*b.x-x*b.z,x*b.y-y*b.x);}
   double dot(V b){return x*b.x+y*b.y+z*b.z;}
   double len(){return sqrt(dot(this));}
   V norm(){return mul(1./max(1e-7,len()));}
   V rz(double a){return new V(x*cos(a)-y*sin(a),x*sin(a)+y*cos(a),z);}
   V ry(double a){return new V(x*cos(a)-z*sin(a),y,x*sin(a)+z*cos(a));}
   V rx(double a){return new V(x,y*cos(a)-z*sin(a),y*sin(a)+z*cos(a));}
   V hd(double k){return new V(pow(max(.0,x),k),pow(max(.0,y),k),pow(max(.0,z),k));}
 }
 interface Path{V at(double x);}
 interface Rate{double f(double x);}
 static final double TAU=PI*2;
 static final V X=new V(1,0,0),Y=new V(0,1,0),Z=new V(0,0,1),ZERO=new V(0,0,0),W=new V(1,1,1),LIGHT=new V(-.48,.72,.41).norm();
 static final V GOLD=c(0xffab43),RISE=c(0x96faff),INDIGO=c(0x6c5eff);
 static V c(int x){return new V((x>>16&255)/255.,(x>>8&255)/255.,(x&255)/255.);}
 static V rainbow(double hue){return c(java.awt.Color.HSBtoRGB((float)fract(hue),.82f,1f));}
 static double sat(double a){return max(0,min(1,a));}
 static double fract(double a){return a-floor(a);}
 static double sq(double a){return a*a;}
 static double env(double a){return sin(PI*sat(a));}
 static double ease(double a){a=sat(a);return a*a*(3-2*a);}
 static double edge(double t,double w){return ease(t/w)*ease((1.-t)/w);}
 static double s(double v){return fract(sin(v*43.17+13.168)*7753.619);}
 static double rand(int idx,int n){return s(3.165*idx+n*74.3+.1133);}
 static double noise(double x){return s(floor(x))+(s(floor(x)+1)-s(floor(x)))*ease(fract(x));}
 static V circle(double a){return new V(cos(a),sin(a),0);}
 static V tangent(double a){return new V(-sin(a),cos(a),0);}
 static V polar(double a,double r,double z){return new V(cos(a)*r,sin(a)*r,z);}
 static V disk(double a,double r,double h){double x=cos(a)*r,z=sin(a)*r;return new V(x,h-.108*x-.226*z,z);}
 V free(double a,double r,double z,double lean,double roll){return polar(a,r,z).rx(localFrame?lean*.26:lean).rz(roll);}
 static V off(V p,V a,double f){return p.add(a.mul(f));}
 static V unitRandom(int i,int k){double a=rand(i,k)*TAU,h=rand(i,k+17)*2.-1.;return polar(a,sqrt(1.-h*h),h);}
 static V bez(V a,V b,V c,double s){return a.mix(b,s).mix(b.mix(c,s),s);}
 FloatBuffer verts;

 void dispose(){
   Viewer.uniforms.keySet().removeIf(k->k.startsWith(prog+":"));
   glDeleteBuffers(vbo);glDeleteVertexArrays(vao);glDeleteProgram(prog);
   org.lwjgl.system.MemoryUtil.memFree(verts);
 }
 final int prog,vao,vbo;
 double time;
 int id;
 V cam,side,up,tint,hot,white;
 // Gas-disc basis matches field.frag exactly, including the small longitudinal slope.
 static final V NORMAL=new V(.108,1.,.226).norm(),DX=new V(1.,-.108,0.).norm(),DZ=DX.cross(NORMAL).norm();
 static V meridian(double a){return DX.mul(cos(a)).add(DZ.mul(sin(a)));}
 static V equator(double a,double r,double h){return meridian(a).mul(r).add(NORMAL.mul(h));}
 static V ahead(double a){return DX.mul(sin(a)).sub(DZ.mul(cos(a)));}
 // 1 = a path parameterized directly in disc coordinates.
 // 2 = composite drawn as a small moving frame fixed to the disc, preserving local shape.
 // 0 = independent sparks, isolated floating objects, non-band surface fields or volume.
 static int carrier(int id){return switch(id){
    case 0,1,2,7,8,21,23,24,26,36,41,43,45,50,51,52,53,54 -> 1;
    case 3,4,5,6,9,10,11,12,13,16,17,18,20,22,25,28,29,30,31,32,33,37,38,39,42,44,46,47,48 -> 2;
    case 14,15,19,27,34,35,40,49 -> 0;
    default -> throw new IllegalArgumentException("No frame "+id);
 };}
 boolean localFrame;
 V basisU,basisV,basisW; double frameScale;
 static double transport(int id){return switch(id){
   case 4,20,48 -> -.50;
   case 12 -> -.87;
   case 28,31 -> -.33;
   case 38 -> -.48;
   default -> -.24;
 };}
 void frame(){
   localFrame=carrier(id)==2;
   if(!localFrame)return;
   double angle=transport(id)*time;
   basisU=meridian(angle);basisV=meridian(angle+PI*.5);basisW=NORMAL.mul(-1.);
   frameScale=switch(id){
     case 3,46,20,22,28,31,48->1.109;
     case 4,13,16,17,18,29,32,33,37,38,42,44->1.245;
     default->1.182;
   };
   cam=frameVector(cam).mul(1./frameScale);side=frameVector(side);up=frameVector(up);
 }
 V frameVector(V a){return new V(a.dot(basisU),a.dot(basisV),a.dot(basisW));}
 int peak,opaque;
 static final int SOLID=0,LINE=1,GLOW=2,STAR=3,WIND=4,WATER=5,FIRE=6,PULSE=7,BUBBLE=8,VAPOR=9,INK=10,AURORA=11,RIP=12,ICE=13,FLAT=14,SILK=15,FLARE=16;
 Vortex()throws Exception{
   prog=Viewer.program("tides.vert","tides.frag");
   verts=org.lwjgl.system.MemoryUtil.memAllocFloat(11*6144);
   vao=glGenVertexArrays();vbo=glGenBuffers();glBindVertexArray(vao);glBindBuffer(GL_ARRAY_BUFFER,vbo);
   // Attachments reuse scene depth, already populated for the current frame.
   int cursor=0,n=0;
   for(int sz:new int[]{3,3,2,3}){
    glEnableVertexAttribArray(n);glVertexAttribPointer(n++,sz,GL_FLOAT,false,11*4,cursor*4L);cursor+=sz;
   }
 }
 int draw(Matrix4f vp,Vector3f eye,Vector3f center,Viewer.View c,Vector3f ink){
   time=c.time; id=c.effect;
   cam=new V(eye.x-center.x,eye.y-center.y,eye.z-center.z);
   side=Y.cross(cam).norm(); up=cam.cross(side).norm();
   frame();
   tint=new V(ink.x,ink.y,ink.z).hd(1.42);hot=tint.hd(.57).mix(W,.21);white=hot.mix(W,.67);
   verts.clear();opaque=0;
   if(id>=0&&c.energy>.0001&&c.power>.0001)emit();
   int n=verts.position()/11;peak=max(peak,n);
   if(n==0)return 0;
   glBindFramebuffer(GL_READ_FRAMEBUFFER,Viewer.fx.fbo);
   glBindFramebuffer(GL_DRAW_FRAMEBUFFER,Viewer.scene.fbo);
   glBlitFramebuffer(0,0,Viewer.W,Viewer.H,0,0,Viewer.W,Viewer.H,GL_COLOR_BUFFER_BIT,GL_NEAREST);
   Viewer.scene.use();
   glDepthMask(true);glClear(GL_DEPTH_BUFFER_BIT);
   verts.flip();
   glBindVertexArray(vao);glBindBuffer(GL_ARRAY_BUFFER,vbo);
   glBufferData(GL_ARRAY_BUFFER,verts,GL_STREAM_DRAW);
   Viewer.run(prog);
   Viewer.u("vp",vp);Viewer.u("eye",eye);Viewer.u("center",center);Viewer.u("time",c.time);
   Viewer.u("intensity",c.energy*c.power);Viewer.u("power",c.power);
   Viewer.tex("depthMap",3,Viewer.depth);Viewer.tex("base",1,Viewer.fx.color);Viewer.tex("noiseTex",2,Viewer.noise);
   glUniform2f(Viewer.id("viewport"),(float)Viewer.W,(float)Viewer.H);
   glDisable(GL_CULL_FACE);glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);
   glEnable(GL_BLEND);glBlendFuncSeparate(GL_ONE,GL_ONE_MINUS_SRC_ALPHA,GL_ZERO,GL_ONE);
   if(opaque>0)glDrawArrays(GL_TRIANGLES,0,opaque);
   glDepthMask(false);
   glDrawArrays(GL_TRIANGLES,opaque,n-opaque);
   glDepthMask(true);glDisable(GL_BLEND);glDisable(GL_DEPTH_TEST);
   return n;
 }
 void finishOpaque(){opaque=verts.position()/11;}
 void v(V p,V c,double a,double u,double w,int k,double seed){
   if(verts.remaining()<11)verts=org.lwjgl.system.MemoryUtil.memRealloc(verts,verts.capacity()+67584);
   if(localFrame){
     double x=p.x*frameScale,y=p.y*frameScale,z=p.z*frameScale;
     verts.put((float)(x*basisU.x+y*basisV.x+z*basisW.x)).put((float)(x*basisU.y+y*basisV.y+z*basisW.y)).put((float)(x*basisU.z+y*basisV.z+z*basisW.z));
   }else verts.put((float)p.x).put((float)p.y).put((float)p.z);
   verts.put((float)c.x).put((float)c.y).put((float)c.z);
   verts.put((float)u).put((float)w).put((float)a).put((float)k).put((float)seed);
 }
 void patch(V lo,V hi,V lo2,V hi2,V c,V c2,double a,double a2,double u,double u2,int k,double seed){
   v(lo,c,a,u,-1,k,seed);v(hi,c,a,u,1,k,seed);v(hi2,c2,a2,u2,1,k,seed);
   v(lo,c,a,u,-1,k,seed);v(hi2,c2,a2,u2,1,k,seed);v(lo2,c2,a2,u2,-1,k,seed);
 }
 void face(V p,V q,V r,V c,double a,int kind,double seed){
   v(p,c,a,.0,-1.,kind,seed);v(q,c,a,.0,1.,kind,seed);v(r,c,a,1.,0.,kind,seed);
 }
 void card(V p,double sx,double sy,double rot,V color,double a,int k,double noise){
   if(a<.001||sx<=0||sy<=0)return;
   V across=side.mul(cos(rot)).add(up.mul(sin(rot))).mul(sx), lift=up.mul(cos(rot)).sub(side.mul(sin(rot))).mul(sy);
   patch(p.sub(across).sub(lift),p.sub(across).add(lift),p.add(across).sub(lift),p.add(across).add(lift),color,color,a,a,-1,1,k,noise);
 }
 void spot(V p,double r,V c,double a){card(p,r,r,0,c,a,GLOW,0);}
 void star(V p,double r,V c,double a,double t){card(p,r,r*1.27,t,c,a,STAR,.2);}
 void ray(V a,V b,double w,V col,double str){ray(a,b,w,w,col,col,str,str,LINE);}
 void ray(V a,V b,double w1,double w2,V c,V d,double start,double end,int kind){
   V across=b.sub(a).cross(cam.sub(a)).norm();
   patch(a.sub(across.mul(w1)),a.add(across.mul(w1)),b.sub(across.mul(w2)),b.add(across.mul(w2)),c,d,start,end,0.,1.,kind,1.);
 }
 void streak(V a,V b,double w,V c,double str){
   ray(a,b,w*.10,w,c,c.mix(W,.36),0,str,LINE);
   spot(b,w*1.7,c,str*.63);
 }
 void strip(int n,Path path,Path axis,Rate width,Path color,Rate opacity,int k,double seed){
   V lo=null,hi=null,last=null,old=null;
   double a0=0,u0=0;V cp=path.at(0),next=path.at(1./n),prev=cp;
   for(int i=0;i<=n;i++){
    double u=i/(double)n,sz=width.f(u);
    V tint=color.at(u);
    V normal=axis==null?next.sub(prev).cross(cam.sub(cp)).norm():axis.at(u).norm();
    if(old!=null&&normal.dot(old)<0)normal=normal.mul(-1);
    old=normal;
    V b=normal.mul(sz),left=cp.sub(b),right=cp.add(b);
    double a=opacity.f(u);
    if(i!=0)patch(lo,hi,left,right,last,tint,a0,a,u0,u,k,seed);
    lo=left;hi=right;last=tint;a0=a;u0=u;
    prev=cp;cp=next;next=i>=n-1?cp:path.at((i+2.)/n);
   }
 }
 void ribbon(int n,Path curve,double w,V col,double a,int k,double seed){
  strip(n,curve,null,t->w*(.035+.965*pow(env(t),.58)),t->col,t->a*edge(t,.11),k,seed);
 }
 void loop(int n,Path curve,double w,V col,double a,int k){
  strip(n,curve,null,t->w,t->col,t->a,k,3.);
 }
 void flick(V pos,V dir,double len,double w,V col,double alpha){
    V q=pos.add(dir.mul(len));
    streak(pos,q,w,col,alpha);
 }

 V axis(double a,int i){return polar(a,1.,.32*cos(a*2.+i)).norm();}
 void prism(V p,V dir,double r,double h,double angle,V dye,double power,int type,int sides,double seed){
    V n=dir.norm(),u=n.cross(abs(n.y)<.8?Y:X).norm(),w=n.cross(u);
    V top=p.add(n.mul(h)),bot=p.sub(n.mul(h*(type==0?.75:.62)));
    V prev=null,first=null;
    for(int j=0;j<=sides;j++){
      double a=TAU*j/sides+angle;
      double dv=type==0?.75+.59*s(seed+6.17*(j%sides)):1.;
      V k=p.add((u.mul(cos(a)).add(w.mul(sin(a)))).mul(r*dv)).add(n.mul((s(seed+3.61*(j%sides))-.5)*h*(type==0?.72:.16)));
      if(j==0)first=k;else{
        if(j==sides)k=first;
        for(int ix=0;ix<2;ix++){
          V peak=ix==0?top:bot;
          V normal=prev.sub(peak).cross(k.sub(peak)).norm().mul(ix==0?1.:-1.);
          if(normal.dot(cam.sub(p))<0)continue;
          double lum=sat(.49+normal.dot(LIGHT)*.5);
          double glint=pow(max(0,normal.dot(cam.sub(p).norm().add(LIGHT).norm())),17.);
          V shade;
          if(type==0)shade=dye.mul(.24+.8*lum).add(tint.mul(.14)).add(W.mul(glint*.37));
          else if(type==1)shade=dye.hd(1.65).mul(.33+lum).add(dye.hd(.35).mul(.66*glint+pow(lum,3)*.36));
          else shade=dye.mul(.18+.6*lum).add(W.mul(.96*glint+.47*pow(lum,7)));
          face(prev,k,peak,shade,power,type==1?ICE:SOLID,seed);
        }
      }
      prev=k;
    }
 }
 void box(V p,V e,double yaw,double pitch,double roll,V dye,double strength,double flash){
    V a=X.rx(pitch).ry(yaw).rz(roll),b=Y.rx(pitch).ry(yaw).rz(roll),c=Z.rx(pitch).ry(yaw).rz(roll);
    V[] d={a.mul(e.x),b.mul(e.y),c.mul(e.z)};
    for(int i=0;i<3;i++){
        V ax=d[i];
        if(ax.dot(cam.sub(p))<0)ax=ax.mul(-1);
        V pt=p.add(ax),u=d[(i+1)%3],v=d[(i+2)%3],normal=ax.norm();
        double f=.25+.58*sat(normal.dot(LIGHT))+.15*abs(normal.y);
        V shader=dye.mul(f).add(W.mul(.31*pow(max(0,normal.dot(cam.sub(p).norm().add(LIGHT).norm())),12.))).add(hot.mul(flash));
        patch(pt.sub(u).sub(v),pt.add(u).sub(v),pt.sub(u).add(v),pt.add(u).add(v),shader,shader,strength,strength,-1.,1.,SOLID,0);
    }
 }
 void scope(V p,double r,int count,V color,double weight,double phase,double tilt,double z){
    double a=phase;
    for(int i=0;i<count;i++){
     V n=polar(a,r,z).rx(tilt),m=polar(a+TAU/count,r,z).rx(tilt);
     ray(p.add(n),p.add(m),weight,color,1.04);a+=TAU/count;
    }
 }
 // Non-identical trails. Offsets and spin remain continuous with time.
 void dust(int count,double speed,double range,double size,V dye,int mode,int key){
   for(int i=0;i<count;i++){
      double q=rand(i,key+1),p=rand(i,key+4),h=rand(i,key+3),b=rand(i,key+19);
      double f=fract(rand(i,key)+time*speed*(.6+.76*p)),a=q*TAU-time*speed*(1.72+.89*h)-f*.96;
      double r=range+1.72*p-(1.74+2*p)*f;
      double y=(b-.5)*4.+sin(a*3.-time+p*13.)*.61;
      V loc=free(a,r,y,.33*sin(q*TAU+time*.8),-.08);
      double w=size*(.33+.82*h),opacity=edge(f,.23)*(.52+.58*b);
      if(mode==STAR)star(loc,w,dye,opacity,time*.28+p);
      else if(mode==BUBBLE)card(loc,w,w,.0,dye,opacity,mode,p);
      else if(mode==SOLID)box(loc,new V(w,w*.82,w*.9),a+f*3.,a+.5,time+q,dye,opacity,.23);
      else if(mode==PULSE)streak(loc.add(tangent(a).mul(w*6.6)),loc,w*.42,dye,opacity);
      else spot(loc,w,dye,opacity);
   }
 }
 void bolt(int key,V a,V b,double size,V shade,double width,double power,int n,boolean branches){
    V prev=a;
    double clock=time*8.72+key*31.;
    V along=b.sub(a).norm(),u=along.cross(cam.sub(a)).norm(),v=along.cross(u);
    for(int i=1;i<=n;i++){
       double t=i/(double)n;
       double y=((noise(clock+i*77.12)-.5)+.74*(noise(clock*.75+i*9.2)-.5))*size;
       double z=(noise(clock+i*188.47)-.5)*size;
       V next=a.mix(b,t).add(u.mul(y*pow(env(t),.62))).add(v.mul(z*env(t)));
       double l=width*(.26+sin(PI*(t-.5/n))*.89);
       ray(prev,next,l*4.,shade,power*.27);ray(prev,next,l,shade.mix(W,.53),power*1.16);
       if(branches&&i%5==3&&i<n-1){
         V dest=next.add(u.mul((rand(i,key)<.5?-1.:1.)*size*(.49+rand(i,key+1)*1.14))).add(along.mul(.7+size));
         bolt(i+key*13,next,dest,.53*size,shade,width*.55,power*.78,6,false);
       }
       prev=next;
    }
 }
 void petals(V pos,V forward,double size,V hue,double strength,double angle){
   V ax=forward.norm(),tan=ax.cross(cam.sub(pos)).norm(),wide=tan.mul(cos(angle)).add(tan.cross(ax).mul(sin(angle)));
   V root=pos.sub(ax.mul(size*.62)),tip=pos.add(ax.mul(size*.92)),bend=pos.add(ax.mul(size*.18)).add(tan.cross(ax).mul(size*.17));
   V p=pos.add(wide.mul(size*.37)),q=pos.sub(wide.mul(size*.37));
   face(root,p,bend,hue.mul(.54),strength,SOLID,0);face(p,bend,tip,hue,strength,SOLID,0);
   face(root,q,bend,hue.mix(W,.16),strength,SOLID,0);face(q,bend,tip,hue.mul(1.49),strength,SOLID,0);
   ray(root,tip,size*.058,hot,strength*.6);
 }
 void cloud(V p,double r,double phase,V dye,double a,int type){
   card(p,r,r*.92,.35*sin(time+phase),dye,a,type,phase);
 }
 void shock(double phase,double r,double end,double w,V col,double strength,double tilt){
   double u=fract(phase);double rad=r+(end-r)*(1.-sq(1.-u));
   loop(106,k->free(k*TAU,rad,0.,tilt,.115),w*(1.26-u*.78),col,strength*edge(u,.24)*(1-.5*u),LINE);
 }
}
