package dev.eotp.core.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Model-space revolver optics. Frames are 60 Hz action samples including tick interpolation.
 * No persistent particle list, framebuffer copies, GUI coordinates or shader uniforms.
 * All vector inputs are final affine bone matrices in the same view / render pass.
 */
final class TrinityRevolverFx {
    private TrinityRevolverFx() {}
    static final float BORE_X=-20.17f, BORE_Y=2.71f, DRUM_X=-.771f, DRUM_Y=1.9855f;
    private static final float PI=(float)Math.PI, TAU=2*PI;
    private static final int INK=0x101625, GOLD=0xe69a4a, PEARL=0xffedbb;
    private static final float[][] CENTRES={
            {-12.96f,4.007f,.917f},{-12.472f,.56f,1.242f},
            {-12.472f,.56f,-1.242f},{-12.96f,4.007f,-.917f}};
    private static final float[] SPIKES={16.9f,8.7f,17.7f,7.2f};
    private static final float[] LEAN={.035f,.17f,-.025f,-.04f};

    // Original prism order, tint keys and angular cadence. Index 3 comes from the equipped metal.
    private static final int[] PRISM={0x5bc2ff,0xff88c7,0x70e6a7};
    private static final int[] AFFINITY={0x497fda,0xc2cfce,0xf2992b};
    private static final int WHITE=0xfffdfc;
    private static final float[] TURN={14,86,17,36,20,-34,23,-123,26,-199,29,-265,32,-327,36,-372,40,-385};
    private static final float[] PEAK={14,.38f,17,.68f,20,.90f,22,1,26,.55f,30,1,32,.94f,36,.22f,40,0};
    private static final float[] GAIN={14,1.27f,18,1.31f,22,1.16f,26,1.34f,30,1.24f,32,1.39f,36,1,40,1};
    private static final float[] PHASE={0,2.70f,1.43f,4.55f};
    private static float key(float t,float[] keys){
        int q=2;
        while(q+2<keys.length&&keys[q]<t)q+=2;
        float v=sat((t-keys[q-2])/(keys[q]-keys[q-2]));
        return keys[q-1]+v*(keys[q+1]-keys[q-1]);
    }
    static float phase(float t){return key(t,TURN)*(PI/180f);}
    static int prism(int k,int metal){int i=k&3;return i==3?metal:PRISM[i];}
    private static int spectrum(float angle,float rotation,float radius,int metal){
        // The same hue sectors as the old light brush. Sharper saturation on the outer lip.
        float sum=0,red=0,green=0,blue=0;
        for(int i=0;i<4;i++){
            float d=angle-rotation-PHASE[i],a=cos(d+.58f*(radius-.88f));
            float weight=(float)Math.exp(3.45f*a)*(1+.33f*cos(d-.99f));
            int c=prism(i,metal);
            float r=c>>16&255,g=c>>8&255,b=c&255;
            red+=r*r*weight;green+=g*g*weight;blue+=b*b*weight;sum+=weight;
        }
        return Math.round((float)Math.sqrt(red/sum))<<16|
                Math.round((float)Math.sqrt(green/sum))<<8|Math.round((float)Math.sqrt(blue/sum));
    }

    // Delay registration until a live client draws the effect. Hand and level both use LEQUAL.
    private static final class Pass {
        static final RenderType OPAQUE=layer(true), VAPOUR=layer(false);
        static RenderType layer(boolean solid) {
            return RenderType.create(solid?"eotp_trinity_edge":"eotp_trinity_wisp",
                    DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 8192, false, false,
                    RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorShader))
                        .setTransparencyState(solid?RenderStateShard.NO_TRANSPARENCY:RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(solid?RenderStateShard.COLOR_DEPTH_WRITE:RenderStateShard.COLOR_WRITE)
                        .setCullState(RenderStateShard.NO_CULL).createCompositeState(false));
        }
    }

    static boolean active(String action,float t){
        return switch(action){
            case "fire" -> t>=0 && t<18;
            case "equip" -> t>14 && t<40;
            case "reload" -> t>28 && t<99;
            default -> false;
        };
    }

    static void render(MultiBufferSource buffers,Matrix4f model,Matrix4f drum,String action,
                       float t,int metal,int light,boolean firstPerson,Matrix4f[] bones,Matrix4f initialBore,boolean showHelper) {
        if(!active(action,t))return;
        for(int pass=0;pass<2;pass++){
            boolean core=pass==0;
            var out=buffers.getBuffer(core?Pass.OPAQUE:Pass.VAPOUR);
            draw((x,y,z,rgba)->out.addVertex(x,y,z).setColor(rgba),core,model,drum,
                    action,t,metal,light,firstPerson,bones,initialBore,showHelper);
        }
    }

    @FunctionalInterface interface Sink { void vertex(float x,float y,float z,int argb); }
    // Shared by the game adapter and the offscreen renderer. Positions are never projected twice.
    static void draw(Sink sink,boolean core,Matrix4f model,Matrix4f drum,String action,
                     float t,int metal,int light,boolean firstPerson,Matrix4f[] bones,Matrix4f initialBore,boolean showHelper){
        if(!active(action,t))return;
        int variant=AFFINITY[Math.clamp(metal,0,2)];
        float floor="reload".equals(action)?.77f:.945f;
        float exposure=floor+(1-floor)*(Math.max(light>>>4&15,light>>>20&15)/15f);
        Brush b=new Brush(sink,core,exposure);
        if("fire".equals(action)){
            float size=firstPerson?1:.76f;
            if(t<6)b.flash(model,t,variant,size);
            b.wake(initialBore!=null?initialBore:model,t,variant,size);
            return;
        }
        if("equip".equals(action)){
            if(bones!=null && bones.length>=9)b.iris(model,bones,t,variant,firstPerson);
            return;
        }
        float fade=smooth(28,40,t)*(1-smooth(80,99,t));
        if(t<86 && bones!=null && bones.length>=9)
            new Brush(sink,core,Math.max(.98f,exposure)).reloadOrbit(model,bones,t,variant,fade,firstPerson);
        if(t>47 && t<99){
            if(firstPerson && showHelper && !core && bones!=null && bones.length>=18)b.thread(model,drum,bones,t);
            if(t>76)b.seat(drum,t);
        }
    }

    private static float sin(float x){return (float)Math.sin(x);}
    private static float cos(float x){return (float)Math.cos(x);}
    private static float sat(float x){return Math.clamp(x,0,1);}
    private static float smooth(float a,float b,float t){
        float u=sat((t-a)/(b-a));
        return u*u*(3-2*u);
    }
    private static int mix(int a,int b,float x){
        int v=Math.round(sat(x)*256),u=256-v;
        return (((a&0xff00ff)*u+(b&0xff00ff)*v)>>>8&0xff00ff)
               |(((a&0x00ff00)*u+(b&0x00ff00)*v)>>>8&0x00ff00);
    }
    private static int alpha(int color,float a){return color&0xffffff|Math.round(255*sat(a))<<24;}
    private static Vector3f p(Matrix4f m,float x,float y,float z){
        return m.transformPosition(x,y,z,new Vector3f());
    }
    private static Vector3f delta(Vector3f from,Vector3f to){return new Vector3f(to).sub(from);}
    private static Vector3f at(Vector3f base,Vector3f axis,float amount){
        return new Vector3f(base).fma(amount,axis);
    }
    private static Vector3f unit(Vector3f v){
        return v.lengthSquared()<1.e-14f?v.set(0,1,0):v.normalize();
    }

    private static final class Brush {
        final Sink out;
        final boolean core;
        final float exposure;
        Brush(Sink sink,boolean solid,float light){out=sink;core=solid;exposure=light;}
        void emit(Vector3f p,int c){
            int light=mix(0,c,exposure);
            out.vertex(p.x,p.y,p.z,light|(core?0xff000000:c&0xff000000));
        }
        void face(Vector3f a,Vector3f b,Vector3f c,Vector3f d,int x,int y,int z,int w){
            emit(a,x);emit(b,y);emit(c,z);emit(d,w);
        }
        // Vertex alpha ends at zero on both outer edges. No rectangular sprites.
        void soft(Vector3f a,Vector3f b,Vector3f u,Vector3f v,int ca,int cb){
            face(a,b,new Vector3f(b).add(v),new Vector3f(a).add(u),ca,cb,cb&0xffffff,ca&0xffffff);
            face(a,b,new Vector3f(b).sub(v),new Vector3f(a).sub(u),ca,cb,cb&0xffffff,ca&0xffffff);
        }
        void band(Vector3f a,Vector3f b,Vector3f u,Vector3f v,int ca,int cb){
            face(new Vector3f(a).sub(u),new Vector3f(b).sub(v),
                    new Vector3f(b).add(v),new Vector3f(a).add(u),ca,cb,cb,ca);
        }
        static Vector3f flare(Matrix4f gun,float f,float r,float a,float s){
            return p(gun,BORE_X-f,BORE_Y+r*cos(a)-s*sin(a),r*sin(a)+s*cos(a));
        }
        // Only the short jet recoils with the barrel. Nothing is attached to the HUD.
        void flash(Matrix4f gun,float t,int metal,float size){
            float heat=1-smooth(1.6f,6,t);
            float r=size*heat;
            Vector3f root=p(gun,BORE_X,BORE_Y,0);
            Vector3f nose=flare(gun,(18.0f+1.4f*t)*r,0,0,0);

            for(int k=0;k<4;k++){
                float a=k*PI*.5f+.18f*t;
                int edge=prism(k,metal);
                Vector3f b=flare(gun,1.35f*r,1.15f*r,a,0);
                Vector3f c=flare(gun,2.10f*r,1.42f*r,a+PI*.5f,0);
                if(core){
                    face(root,b,nose,c,WHITE,edge,mix(edge,WHITE,.82f),prism(k+1,metal));
                }else{
                    soft(root,nose,delta(root,b).mul(1.65f),delta(root,c),
                            alpha(edge,heat*.62f),alpha(edge,0));
                }
            }
        }

        // The prism discharges along the bore. A white four-point flare grows a
        // short distance ahead of it. The four colours meet at a single core.
        void star(Matrix4f g,float t,int metal,float size){
            float hot=1-smooth(5.10f,6,t);
            if(hot<=0)return;
            float spark=smooth(.2f,2.7f,t), scale=size*(1-.32f*smooth(3.3f,6,t))*hot;
            float offset=(-2.8f-.32f*spark)*size;
            float theta=.003f+.011f*sin(.36f*t);
            Vector3f hub=flare(g,offset,0,0,0);
            for(int k=0;k<4;k++){
                float a=theta+k*(PI*.5f);
                int dye=prism(k,metal),next=prism(k+1,metal);
                float reach=((k&1)==0?(7.4f+9.4f*spark):(5.3f+2.33f*spark))*scale;
                float shoulder=((k&1)==0?1.22f:.96f)*scale;
                Vector3f high=flare(g,offset-.47f*size,reach,a,.06f*scale);
                Vector3f L=flare(g,offset-.69f*size,1.42f*scale,a,shoulder);
                Vector3f R=flare(g,offset-.69f*size,1.42f*scale,a,-shoulder);
                if(core){
                    int cap=mix(0x151822,mix(dye,WHITE,.76f),hot);
                    face(hub,L,high,R,WHITE,WHITE,cap,WHITE);
                }else{
                    Vector3f waist=flare(g,offset-1.02f*size,0,0,0);
                    Vector3f axis=delta(waist,flare(g,offset-1.02f*size,0,a,1));
                    Vector3f far=flare(g,offset-.95f*size,reach*.91f,a,0);
                    soft(waist,far,new Vector3f(axis).mul(2.7f*scale),new Vector3f(axis).mul(.24f*scale),
                            alpha(mix(dye,WHITE,.30f),.91f*hot),alpha(dye,.21f*hot));
                    soft(waist,far,new Vector3f(axis).mul(.85f*scale),new Vector3f(axis).mul(.045f*scale),
                            alpha(WHITE,hot),alpha(WHITE,.66f*hot));
                }
                // A curved flame layer and an inner filament. Offset the hue of
                // each filament by one crystal so all four remain visible in recoil.
                Vector3f prev=null,v=null;int old=0;
                for(int i=0;i<=16;i++){
                    float f=i/16f,twist=(.20f+.94f*f+.146f*t);
                    float u=a+twist;
                    float r=(1.55f+5.64f*f+.67f*sin(f*PI))*scale;
                    float z=offset-.25f-.52f*cos(f*PI)-.39f*sin(u*2.0f);
                    Vector3f pos=flare(g,z,r,u,0);
                    float w=scale*(.56f+1.08f*sin(f*PI))*(1-f*f);
                    Vector3f up=delta(pos,flare(g,z,r,u,w));
                    int col=mix(mix(WHITE,dye,smooth(.01f,.56f,f)),next,.26f*f*f);
                    if(prev!=null){
                        if(core){
                            Vector3f e0=at(prev,v,-.69f),e1=at(pos,up,-.69f);
                            int low=mix(0x0f1216,dye,.59f-.47f*f);
                            face(e0,e1,pos,prev,low,low,col,old);
                            face(prev,pos,at(pos,up,.53f),at(prev,v,.53f),old,col,
                                    mix(dye,WHITE,.25f),mix(dye,WHITE,.34f));
                        }else{
                            soft(prev,pos,new Vector3f(v).mul(1.65f),new Vector3f(up).mul(1.65f),
                                    alpha(old,.54f*(1-f)),alpha(col,.49f*(1-f)));
                        }
                    }
                    prev=pos;v=up;old=col;
                }
            }
            // Shards of the fourth crystal pass the exposed side of the rotating flare.
            for(int k=0;k<4;k++){
                int color=prism(k+3,metal);
                float angle=PI*.5f*k+.31f+.086f*t;
                Vector3f prev=null,width=null;
                for(int j=0;j<=12;j++){
                    float u=j/12f;
                    float a=angle+.67f*u;
                    float reach=(2.32f+u*(6.75f+.9f*spark))*scale;
                    float w=(.88f+.56f*sin(PI*u))*(1-u)*scale;
                    Vector3f point=flare(g,offset-2.22f,reach,a,0);
                    Vector3f axis=delta(point,flare(g,offset-2.22f,reach,a,w));
                    if(prev!=null){
                        if(core){
                            band(prev,point,width,axis,mix(color,WHITE,.51f*(1-u)),mix(color,WHITE,.2f*(1-u)));
                        }else{
                            soft(prev,point,new Vector3f(width).mul(2.87f),new Vector3f(axis).mul(2.87f),
                                    alpha(color,.66f*hot),alpha(color,.53f*hot));
                        }
                    }
                    prev=point;width=axis;
                }
            }
            float heat=scale*(2.28f+1.42f*spark);
            if(core){
                Vector3f c=flare(g,offset-.93f,0,0,0);
                for(int i=0;i<32;i++){
                    float a=i*(TAU/32),b=(i+1)*(TAU/32);
                    float r=heat*(.91f+.16f*cos(a*4+t*.035f)+.035f*sin(7*a));
                    float q=heat*(.91f+.16f*cos(b*4+t*.035f)+.035f*sin(7*b));
                    Vector3f u=flare(g,offset-.73f,r,a,0),w=flare(g,offset-.73f,q,b,0);
                    face(c,u,w,c,WHITE,0xfffefb,WHITE,WHITE);
                }
            }else{
                Vector3f c=flare(g,offset-3.32f,0,0,0);
                for(int i=0;i<40;i++){
                    float a=i*(TAU/40),b=(i+1)*(TAU/40);
                    int col=spectrum(a,-.21f*t-1.23f,.72f,metal),end=spectrum(b,-.21f*t-1.23f,.72f,metal);
                    Vector3f u=flare(g,offset-3.31f,heat*(.91f+.17f*cos(4*a+t*.035f)),a,0),w=flare(g,offset-3.31f,heat*(.91f+.17f*cos(4*b+t*.035f)),b,0);
                    Vector3f l=flare(g,offset-3.28f,heat*1.7f,a,0),r=flare(g,offset-3.28f,heat*1.7f,b,0);
                    Vector3f s=flare(g,offset-3.16f,heat*3.15f,a,0),v=flare(g,offset-3.16f,heat*3.15f,b,0);
                    int bright=alpha(WHITE,.98f*hot);
                    face(c,u,w,c,bright,bright,bright,bright);
                    int ca=alpha(mix(col,WHITE,.36f),.60f*hot),cb=alpha(mix(end,WHITE,.36f),.60f*hot);
                    face(u,l,r,w,bright,ca,cb,bright);
                    face(l,s,v,r,ca,col,end,cb);
                }
            }
        }

        // The cross and its cooling residue occupy the plane left behind at ignition.
        // Directly sample the shot's original pose in this pass (including the same
        // hand and parent transform), so recoil cannot drag the ink up the screen.
        void wake(Matrix4f gun,float t,int metal,float size){
            float hot=1-smooth(5.1f,6,t);
            gun=new Matrix4f(gun).translate(-18f*size,.71f*size,.74f*size);
            float soot=smooth(5.55f,9,t);
            float collapse=1-smooth(9.48f,18,t);
            float span=size*collapse;
            float scale=gun.getScale(new Vector3f()).y*span;
            float heat=smooth(0,2,t)*hot;
            float roll=.09f+.09f*cos(t*.51f)+.27f*(1-collapse);
            int shadow=mix(0x100c12,0x030305,soot);
            int amber=mix(0x302836,0x160d17,soot);
            int light=mix(amber,WHITE,hot);
            int coreTint=mix(shadow,WHITE,hot);
            Vector3f root=p(gun,BORE_X,BORE_Y,0);
            Vector3f hub=flare(gun,1.85f*span,0,0,0);
            for(int k=0;k<4;k++){
                float a=roll+k*PI*.5f+LEAN[k]-.114f;
                float h=SPIKES[k]*span*(.88f+.12f*cos(t*.56f+k));
                float w=((k&1)==0?1.52f:1.77f)*span*(1+.26f*hot);
                int dye=prism(k,metal);
                int next=prism(k+1,metal);
                int prior=prism(k+3,metal);
                int enamel=mix(amber,mix(dye,WHITE,.17f),hot);
                int rim=mix(shadow,dye,.070f+.10f*hot);
                float bend=sin(k*1.4f+t*.48f);
                if(core){
                    Vector3f prevL=root,prevR=root,prevM=hub;
                    int oldEdge=coreTint,oldSpine=coreTint;
                    // A folded, torn vane. Set out the two sides independently so the
                    // dark remnants hook back as a single shape after the flash breaks.
                    for(int j=1;j<=10;j++){
                        float u=.1f*j;
                        float depth=(1.5f+1.12f*sin(u*PI+1.3f*k)+u*.85f)*span;
                        float wave=sin(2.1f*k+t*.39f+u*7.2f);
                        float drift=(wave*.96f+bend*.7f+u*.23f)*(1-u*.22f)*w;
                        float half=w*(.86f+.20f*wave)*(.28f+.9f*sin(PI*u))*(1-u)
                                *(1.18f-.62f*soot);
                        float tooth=(j==3||j==7?.51f:j==2||j==6?1.52f:1);
                        Vector3f l=flare(gun,depth,u*h,a,drift-half*tooth);
                        Vector3f r=flare(gun,depth+.48f*span*(1-u),u*h,a,drift+half);
                        Vector3f m=flare(gun,depth-.67f*span*(1-u),u*h,a,drift);
                        int edge=mix(mix(amber,mix(dye,prior,.23f),hot),rim,smooth(.37f,.93f,u));
                        int spine=mix(mix(light,enamel,smooth(.09f,.47f,u)),shadow,smooth(.60f,.99f,u));
                        face(prevL,l,m,prevM,oldEdge,edge,spine,oldSpine);
                        face(prevM,m,r,prevR,oldSpine,spine,edge,oldEdge);
                        prevL=l;prevR=r;prevM=m;oldEdge=edge;oldSpine=spine;
                    }
                }
                // Fork off the trailing side; the long tip breaks into a few
                // dark chips which are carried outwards while the body shrinks.
                float phi=a+.16f+.087f*bend;
                Vector3f tip=flare(gun,3.06f*span,h*.83f,phi,-.19f*w);
                Vector3f arc=flare(gun,3.56f*span,h*.45f,phi,.65f*w);
                Vector3f low=flare(gun,1.46f*span,h*.28f,a,-.12f*w);
                Vector3f spur=flare(gun,2.04f*span,h*.59f,a,.74f*w);
                if(core){
                    face(low,arc,tip,spur,mix(enamel,next,.3f*hot),mix(rim,prior,.86f*hot),shadow,rim);
                    // Thin, wind-bent tails peel away beyond the primary edge.
                    Vector3f tail=flare(gun,2.84f*span,h*1.07f,a,-.64f*w);
                    Vector3f curl=flare(gun,3.36f*span,h*.91f,a,-.58f*w+.48f*bend*span);
                    Vector3f hook=flare(gun,2.67f*span,h*.8f,a,-.32f*w+.26f*bend*span);
                    face(flare(gun,2.6f*span,h*.64f,a,-.11f*w),curl,tail,hook,shadow,shadow,rim,shadow);
                    // An inlaid luminous edge runs through the fold and cuts to
                    // black between authored samples 5 and 6.
                    Vector3f point=flare(gun,.14f*span,h*(.49f+.51f*heat),a,0);
                    Vector3f x=flare(gun,.06f*span,h*.22f,a,-w*(.09f+.5f*hot));
                    Vector3f y=flare(gun,.08f*span,h*.28f,a,w*(.06f+.43f*hot));
                    face(root,x,point,y,coreTint,mix(light,dye,.64f*hot),mix(rim,dye,heat),mix(light,next,.35f*hot));
                    Vector3f shroud=flare(gun,.04f*span,span*(1.05f+.78f*hot),a,0);
                    Vector3f fold=flare(gun,.1f*span,span*(.85f+1.14f*hot),a+PI*.5f,0);
                    face(root,shroud,fold,root,coreTint,mix(light,coreTint,.74f),coreTint,coreTint);
                }else{
                    if(hot>0){
                        Vector3f axis=unit(delta(low,arc)).mul(scale);
                        Vector3f side=delta(root,flare(gun,0,0,a,span));
                        soft(root,tip,new Vector3f(side).mul(3.6f),side,
                                alpha(dye,.8f*hot),alpha(next,.13f*hot));
                        soft(root,arc,new Vector3f(axis).mul(3.4f),axis,
                                alpha(mix(dye,WHITE,.53f),.68f*hot),alpha(dye,.12f*hot));
                        // A compact radiant core with a refracted shoulder, stopped by
                        // the nearest depth (including the front sight and hand).
                        Vector3f sun=flare(gun,.04f*span,span*1.22f,a,0);
                        Vector3f fringe=flare(gun,.12f*span,span*4.8f,a,0);
                        Vector3f edge=flare(gun,.11f*span,span*4.8f,a+PI*.5f,0);
                        Vector3f lit=flare(gun,.05f*span,span*1.22f,a+PI*.5f,0);
                        int c=alpha(mix(WHITE,dye,.37f),.88f*hot);
                        face(sun,fringe,edge,lit,c,dye,next,alpha(mix(WHITE,next,.37f),.88f*hot));
                    }
                    for(int i=0;i<3;i++){
                        float age=sat((t+.8f*k-1.55f*i)/15.4f);
                        float alive=sin(PI*age);
                        if(alive<.01f)continue;
                        float f=size*(3.4f+3.15f*age+i);
                        float dist=SPIKES[k]*size*(.33f+.39f*age+.122f*i)*(.6f+.4f*collapse);
                        float dir=a+(i==2?-.16f:.27f)+.16f*sin(1.47f*k+i+t*.24f);
                        float v=size*alive*(i==1?.52f:.35f);
                        Vector3f u=flare(gun,f,dist,dir,0);
                        Vector3f end=flare(gun,f+v,dist+4.2f*v,dir,-v);
                        Vector3f l=flare(gun,f,dist+1.1f*v,dir,-1.32f*v);
                        Vector3f r=flare(gun,f-v,dist+1.7f*v,dir,.75f*v);
                        int c=alpha(shadow,sat(1.45f*alive));
                        face(u,l,end,r,c,c,c,alpha(mix(rim,enamel,.24f),alive));
                    }
                }
            }
            if(t<6)star(gun,t,metal,size);
            // The horizontal curl survives the dimming as a black ellipsoid.
            // Leave the interior open rather than filling the centre with smoke.
            for(int k=0;k<2;k++){
                Vector3f last=null,axis=null;
                int old=0;
                for(int j=0;j<=16;j++){
                    float u=j/16f;
                    float a=PI*k+u*(2.92f-.15f*soot)-.76f+.13f*t;
                    float wt=sin(PI*u);
                    float radial=span*(1+.11f*cos(a*3+t*.38f)+.06f*sin(a*6-t*.47f));
                    float y=(1.98f*cos(a)-.73f*sin(a)+.26f*cos(a*3-t*.61f))*radial;
                    float z=6.55f*sin(a)*radial;
                    float f=(1.78f+1.34f*cos(a))*span;
                    Vector3f pos=p(gun,BORE_X-f,BORE_Y+y,z);
                    Vector3f cross=delta(pos,p(gun,BORE_X-f-.55f*span,BORE_Y+y*1.31f,z*1.2f))
                            .mul(wt*(.77f+.36f*soot+.33f*sin(a*4+t*.22f)));
                    int tint=mix(mix(shadow,metal,.04f),mix(light,spectrum(a,-.29f*t,.85f,metal),.88f*hot),(.6f+.33f*hot)*wt);
                    if(last!=null){
                        if(core){
                            face(at(last,axis,-1),at(pos,cross,-1),pos,last,shadow,shadow,tint,old);
                            face(last,pos,at(pos,cross,1),at(last,axis,1),old,tint,shadow,shadow);
                        }else{
                            soft(last,pos,new Vector3f(axis).mul(1.5f),new Vector3f(cross).mul(1.5f),
                                    alpha(old,.43f),alpha(tint,.43f));
                        }
                    }
                    last=pos;axis=cross;old=tint;
                }
            }
        }
        // A moving ellipse belongs to the four free facets, in model space. The two pale
        // prismatic strokes pass at different depths. The third dark calligraphic fold
        // sweeps once through the aperture as the pieces close.
        void iris(Matrix4f gun, Matrix4f[] bones,float t,int metal,boolean first){
            float size=smooth(14,16.4f,t)*(1-smooth(36,40,t));
            if(size<.0001f)return;
            Vector3f co=new Vector3f();
            for(int i=0;i<4;i++){
                float[] k=CENTRES[i];
                co.add(p(bones[5+i],k[0],k[1],k[2]));
            }
            co.mul(.25f);
            Vector3f right=gun.transformDirection(new Vector3f(0,0,-1));
            Vector3f down=gun.transformDirection(new Vector3f(0,-1,0));
            Vector3f front=gun.transformDirection(new Vector3f(1,0,0));
            float turn=phase(t), peak=key(t,PEAK), glow=key(t,GAIN);
            float fold=smooth(31,39,t), pass=smooth(23,30,t);
            float rx=6.84f+2.2f*smooth(14,20,t)-1.53f*pass-3.76f*fold;
            float ry=10.2f-.96f*pass-5.72f*fold;
            co.fma(.64f-.54f*pass,right).fma(.48f+.74f*smooth(18,22,t)*(1-smooth(26,31,t)),down);
            float sweep=smooth(15,22,t), ink=smooth(15,23,t)*(1-smooth(35,40,t));
            float rad=.116f+.088f*sweep+.19f*pass+.13f*smooth(26,31,t);
            for(int strand=0;strand<4;strand++){
                boolean black=strand>=2;
                float drive=black?ink:size*(1+.38f*(1-smooth(17,20,t)))*(1-smooth(33.25f,37,t))*(.38f+.62f*peak);
                if(drive<=.002f)continue;
                int slices=(first?54:32)-(black?6:0);
                Vector3f prev=null,cross=null;
                int tint0=0,core0=0;
                float w0=0;
                // Broad sector, finer inner crescent, falling reverse lip and the final cross stroke.
                float lead=2.38f+.54f*sweep+.17f*sin((t-17)*.54f)-.08f*pass;
                float span=2.13f+1.56f*peak+.13f*sin(turn);
                float head=lead+span*.70f,tail=lead-span*.32f;
                tail-=.22f*(1-smooth(18,22,t));
                if(t<19){float pickup=1-smooth(15,19,t);head-=.88f*pickup;tail-=.76f*pickup;}
                if(strand==1){head-=.14f+.32f*cos(turn);tail+=.12f+.19f*sin(turn);}
                if(strand==2){tail=1.72f-.35f*pass-.34f*fold;head=3.02f+.66f*pass+.34f*peak;}
                if(strand==3){drive*=smooth(22,30,t);tail=.43f;head=3.07f+.48f*pass;}
                if(drive<.001f)continue;
                for(int j=0;j<=slices;j++){
                    float u=(float)j/slices;
                    float a=tail+(head-tail)*u;
                    float wave=cos(2.0f*a-turn-.44f*strand);
                    float radius=switch(strand){
                        case 0 -> .985f+.038f*wave+.033f*sin(3*a+turn);
                        case 1 -> .727f+.055f*wave-.164f*pass+.102f*sin(a-turn)-.053f*cos(2*a+turn);
                        case 2 -> .979f+.098f*sin(2*a-turn)+.083f*u;
                        default -> .73f-.138f*wave;
                    };
                    float height=ry*radius*sin(a);
                    float side=rx*radius*cos(a);
                    float depth=-1.90f+2.3f*cos(a+.64f)+.54f*wave;
                    if(strand==1){
                        // The return blade cuts ahead of the main curve on the second upswing.
                        float cut=smooth(25,30,t)*(1-smooth(32,35,t));
                        height+=cut*(2.87f-2.3f*u)+.68f*cos(turn+2*a);
                        side+=cut*(1.87f-.61f*u);
                        depth+=.29f+cut*1.45f;
                    }
                    if(black)depth-=1.87f;
                    float curtain=smooth(30.4f,36,t);
                    if(black){
                        if(strand==2){
                            float tip=(1-u)*(1-u)*(1-pass);
                            height+=6.2f*tip;
                            side+=2.03f*tip;
                        }else height-=.43f;
                        if(strand==3){
                            side=side*(1-curtain)+curtain*(1-2*u)*rx*1.28f;
                            height=height*(1-curtain)+curtain*((u-.5f)*ry*1.68f-.66f*sin(PI*u));
                            depth+=curtain*6;
                        }
                    }
                    float X=side*cos(rad)-height*sin(rad),Y=height*cos(rad)+side*sin(rad);
                    Vector3f point=new Vector3f(co).fma(X,right).fma(Y,down).fma(depth,front);
                    float polar=a+rad;
                    float edge=(float)Math.pow(Math.max(0,sin(u*PI)),.66f);
                    float spot=.5f+.5f*cos((a-3.93f-.17f*turn)*1.67f);
                    float width=drive*edge*(.91f+.26f*spot+.14f*wave);
                    float amount=black?width*(strand==2?.69f:.68f):
                            width*(strand==0?1.65f:1.15f)*(.43f+.57f*peak)*(1+.089f*pass);
                    Vector3f axis=new Vector3f(right).mul(cos(polar)*amount).fma(sin(polar)*amount,down);
                    if(strand==3&&curtain>0)axis.lerp(new Vector3f(down).mul(.90f*amount).fma(.38f*amount,right),curtain);
                    int hue=spectrum(a,turn+(strand==1?.61f:0),radius,metal);
                    float al=sat(edge*1.9f*drive);
                    float light=smooth(.14f,.91f,peak*glow*(.91f+.13f*wave+.22f*spot));
                    int mid=black?mix(0x05050b,hue,.03f+.035f*wave):
                           mix(hue,WHITE,.17f+.83f*light);
                    if(!core)point.fma(.38f,front);
                    if(j>0){
                        if(core){
                            float ratio=black?.65f:.322f;
                            band(prev,point,new Vector3f(cross).mul(ratio),
                                    new Vector3f(axis).mul(ratio),core0,mid);
                        }else if(!black){
                            // Wide coloured aureole, tightly saturated edges and a twin white filament.

                            for(int sideSign=-1;sideSign<=1;sideSign+=2){
                                Vector3f a0=at(prev,cross,sideSign*.269f),a1=at(point,axis,sideSign*.269f);
                                Vector3f b0=at(prev,cross,sideSign*.84f),b1=at(point,axis,sideSign*.84f);
                                face(a0,a1,b1,b0,alpha(core0,.98f*w0),alpha(mid,.98f*al),
                                        alpha(mix(hue,WHITE,.20f),.89f*al),alpha(mix(tint0,WHITE,.20f),.89f*w0));
                                face(b0,b1,at(point,axis,sideSign*1.80f),at(prev,cross,sideSign*1.80f),
                                        alpha(tint0,.94f*w0),alpha(hue,.94f*al),hue,tint0);
                                face(b0,b1,at(point,axis,sideSign*2.67f),at(prev,cross,sideSign*2.67f),
                                        alpha(tint0,.31f*w0),alpha(hue,.31f*al),hue,tint0);
                            }
                            soft(prev,point,new Vector3f(cross).mul(.49f),new Vector3f(axis).mul(.49f),
                                    alpha(WHITE,.80f*w0),alpha(WHITE,.80f*al));
                        }else{
                            soft(prev,point,new Vector3f(cross).mul(1.66f),new Vector3f(axis).mul(1.66f),
                                    alpha(core0,.77f*w0),alpha(mid,.77f*al));
                        }
                    }
                    prev=point;cross=axis;tint0=hue;core0=mid;w0=al;
                }
            }
        }

        // The four-colour return uses the retimed 60 Hz light brush. Its geometry is
        // tied to the crystal carriers, not the screen. The coloured penumbra
        // rotates with the light, then the narrow reflection folds into the muzzle.
        private static final float[] RETURN={28,69,30,65,36,49,40,32,44,18,48,-6,50,-22,54,-53,
            57,-77,61,-118,65,-158,70,-201,73,-228,76,-256,79,-283,82,-310,85,-337,86,-345};
        // Roll of the stone cradle in the revolver's own coordinate frame.
        private static final float[] TILT={28,54,36,44,44,33,50,30,61,31,65,36,70,43,76,55,82,78,86,63};
        private static final float[] RETURN_LIGHT={
            28,0,32,.18f,36,.34f,40,.53f,44,.57f,48,.59f,50,.685f,54,.88f,57,1,61,.91f,65,.965f,69,1,
            73,1,76,.85f,79,.56f,82,.24f,86,0
        };
        private static final float[] RETURN_WIDTH={
            28,.81f,40,.84f,44,.70f,48,.54f,50,.54f,54,.504f,57,.59f,61,.635f,65,1.08f,
            70,1.08f,73,1.14f,76,1.04f,79,.748f,86,.56f
        };
        void reloadOrbit(Matrix4f gun,Matrix4f[] bones,float t,int metal,float envelope,boolean first){
            if(envelope<.002f || t>=86)return;
            Vector3f centre=new Vector3f();
            for(int i=0;i<4;i++){
                float[] c=CENTRES[i];
                centre.add(p(bones[5+i],c[0],c[1],c[2]));
            }
            centre.mul(.25f).lerp(p(gun,BORE_X,BORE_Y,0),.34f);
            Vector3f right=gun.transformDirection(new Vector3f(0,0,-1));
            Vector3f down=gun.transformDirection(new Vector3f(0,-1,0));
            Vector3f front=gun.transformDirection(new Vector3f(1,0,0));
            // Align the coronas to the open plane of the four stone carriers.
            float phase=key(t,RETURN)*(PI/180f);
            float light=key(t,RETURN_LIGHT);
            // Subpixel opaque rings flicker. Hand the last glints to the
            // colour-only pass and let their opacity vanish at finite width.
            if(core && light<.25f)return;
            float open=smooth(28,43,t),close=smooth(73,86,t);
            float taper=key(t,RETURN_WIDTH);
            float fringe=1+.43f*(1-smooth(58,66,t));
            // Finish every filament after the translucent coloured wings have crossed.
            // This prevents a foreground halo from carving a hard seam into the next core.
            int n=first?46:27;
            int capacity=3*(n+1)-28;
            Vector3f[] path=core?null:new Vector3f[capacity],axes=core?null:new Vector3f[capacity];
            int[] shine=core?null:new int[capacity];
            int size=0;
            float extent=3.36f+5.27f*open+1.29f*smooth(48,61,t)-1.1f*smooth(65,76,t)-3.42f*close;
            float depthRatio=.59f+.35f*smooth(42,69,t);
            float fold=smooth(59,72,t);
            float turn=key(t,TILT)*(PI/180f);
            for (int wing=0;wing<3;wing++){
                // Outer vanishing blade, inner echo and a small contrary glint.
                int count=n-(wing==0?0:wing==1?12:16);
                float strength=wing==0?1:wing==1?.81f:.52f;
                float lead=3.14f+.68f*phase+(wing==0?0:wing==1?1.13f:3.32f)-2.66f*fold;
                float span=(wing==0?4.48f:wing==1?3.34f:2.38f)*(.55f+.45f*open-.22f*close);
                Vector3f prev=null,prevAxis=null;
                int prevHue=0,prevCore=0;
                float prevPower=0;
                for(int j=0;j<=count;j++){
                    float u=(float)j/count;
                    float a=lead+span*u;
                    float shape=(j>0 && j<count)?sin(PI*u):0f;
                    float cap=(float)Math.sqrt(Math.max(0,shape));
                    float wave=sin(2*a-phase+.31f*wing);
                    float rho=(wing==0?1f:wing==1?.77f:1.088f)
                            +.053f*wave+.071f*sin(3*a-.72f*phase)+.077f*(u-.5f);
                    float depth=-.4f+1.95f*cos(a+.63f*wing)+.41f*wave-.7f*wing
                            +fold*.62f*sin(phase+a);
                    float dx=cos(a)*cos(turn)-depthRatio*sin(a)*sin(turn);
                    float dy=cos(a)*sin(turn)+depthRatio*sin(a)*cos(turn);
                    float longSide=extent*rho*dx,shortSide=extent*rho*dy;
                    Vector3f pt=new Vector3f(centre).fma(longSide,right).fma(shortSide,down)
                            .fma(depth+(core?0:.023f),front);
                    float sweep=cap*(1.32f-.59f*u)*(.94f+.128f*wave);
                    float width=(first?1.93f:1.46f)*strength*sweep*Math.max(.25f,light)*taper;
                    Vector3f spread=new Vector3f(right).mul(width*dx).fma(width*dy,down).mul(1/(float)Math.sqrt(dx*dx+dy*dy));
                    int hue=spectrum(a,phase+.38f*wing,rho,metal);
                    float hot=smooth(.094f,.715f,light*(1+.211f*wave))*smooth(0,.32f,cap);
                    int inside=mix(hue,WHITE,.24f+.76f*hot);
                    float power=sat(1.6f*cap)*smooth(0,.36f,light);
                    if(!core) {
                        path[size]=pt;axes[size]=spread;
                        shine[size++]=alpha(inside,.985f*power);
                    }
                    if(prev!=null){
                        if(core){
                            band(prev,pt,new Vector3f(prevAxis).mul(.373f),
                                    new Vector3f(spread).mul(.373f),prevCore,inside);
                        }else{
                            for (int side=-1;side<=1;side+=2) {
                                Vector3f h0=at(prev,prevAxis,side*.32f),h1=at(pt,spread,side*.32f);
                                Vector3f b0=at(prev,prevAxis,side*.73f),b1=at(pt,spread,side*.73f);
                                face(h0,h1,b1,b0,alpha(prevCore,.99f*prevPower),alpha(inside,.99f*power),
                                    alpha(mix(hue,WHITE,.21f),.88f*power),alpha(mix(prevHue,WHITE,.21f),.88f*prevPower));
                                face(b0,b1,at(pt,spread,side*1.68f*fringe),at(prev,prevAxis,side*1.68f*fringe),
                                    alpha(prevHue,.9f*prevPower),alpha(hue,.9f*power),hue,prevHue);
                                face(b0,b1,at(pt,spread,side*2.34f*fringe),at(prev,prevAxis,side*2.34f*fringe),
                                    alpha(prevHue,.32f*prevPower),alpha(hue,.32f*power),hue,prevHue);
                            }

                        }
                    }
                    prev=pt;prevAxis=spread;prevHue=hue;prevCore=inside;prevPower=power;
                }
            }
            if(!core){
                for(int i=1;i<size;i++){
                    // Each cap has zero width and alpha, including both sides of strand breaks.
                    if((shine[i-1]>>>24)==0 && (shine[i]>>>24)==0)continue;
                    soft(path[i-1],path[i],new Vector3f(axes[i-1]).mul(.55f),new Vector3f(axes[i]).mul(.55f),
                            shine[i-1],shine[i]);
                }
            }
        }

        // Amber helix bridges the actual free palm and cartridge centroid. No overlay on the rounds.
        void thread(Matrix4f gun,Matrix4f drum,Matrix4f[] bones,float t){
            float f=smooth(47,53,t)*(1-smooth(88,99,t));
            if(f<.01f)return;
            float scale=gun.getScale(new Vector3f()).y;
            Vector3f hand=p(bones[11],0,0,0);
            Vector3f rounds=new Vector3f();
            for(int n=12;n<=17;n++)rounds.add(p(bones[n],-.025f,0,0));
            rounds.mul(1f/6);
            if(t>85)rounds.lerp(p(drum,DRUM_X+2.68f,DRUM_Y,0),smooth(85,91,t));
            Vector3f axis=delta(hand,rounds);
            float len=axis.length();
            if(len<3*scale)return;
            float limit=1-Math.min(.67f,2.15f*scale/len);
            float parity=gun.determinant3x3()<0?-1:1;
            Vector3f ref=unit(gun.transformDirection(new Vector3f(0,1,0)));
            if(Math.abs(axis.dot(ref))>.88f*len)ref=unit(gun.transformDirection(new Vector3f(0,0,1)));
            Vector3f right=unit(new Vector3f(axis).cross(ref)).mul(parity);
            Vector3f up=unit(new Vector3f(right).cross(axis)).mul(parity);
            for(int strand=0;strand<3;strand++){
                Vector3f last=null,side=null;
                int prev=0;
                for(int k=0;k<=24;k++){
                    float u=k/24f;
                    float wave=sin(PI*u);
                    float phase=2*PI*u-t*.151f+2.094395f*strand;
                    float crest=.5f+.5f*cos(phase+9*u);
                    float power=wave*f*(.65f+.35f*crest);
                    Vector3f r=new Vector3f(right).mul(cos(phase)).fma(sin(phase),up);
                    Vector3f pos=at(hand,axis,limit*u).fma(scale*wave*(1.12f+.48f*crest),r)
                            .fma(wave*Math.min(3.8f*scale,len*.34f),up);
                    Vector3f w=new Vector3f(up).mul(cos(phase)).fma(-sin(phase),right)
                            .mul(scale*(.68f+.45f*crest));
                    int c=alpha(mix(GOLD,PEARL,.66f*crest),power*(strand==0?.84f:.61f));
                    if(last!=null){
                        soft(last,pos,new Vector3f(side).mul(1.9f),new Vector3f(w).mul(1.9f),
                                alpha(GOLD,(prev>>>24)*.0012f),alpha(GOLD,power*.29f));
                        soft(last,pos,new Vector3f(side).mul(.32f),new Vector3f(w).mul(.32f),prev,c);
                    }
                    last=pos;side=w;prev=c;
                }
            }
        }

        void seat(Matrix4f drum,float t){
            float e=smooth(76,82,t)*(1-smooth(86,96,t));
            if(e<.01f)return;
            float radius=2.50f+1.08f*(1-e);
            for(int k=0;k<6;k++){
                float phi=k*TAU/6+.07f*(t-78);
                for(int j=0;j<5;j++){
                    float a=phi+j*.118f;
                    float b=a+.118f;
                    float x=DRUM_X+2.74f;
                    Vector3f u=p(drum,x,DRUM_Y+radius*cos(a),radius*sin(a));
                    Vector3f v=p(drum,x,DRUM_Y+radius*cos(b),radius*sin(b));
                    float w=(core?.11f:.38f)*e;
                    Vector3f l=delta(u,p(drum,x,DRUM_Y+(radius+w)*cos(a),(radius+w)*sin(a)));
                    Vector3f r=delta(v,p(drum,x,DRUM_Y+(radius+w)*cos(b),(radius+w)*sin(b)));
                    if(core)band(u,v,l,r,mix(GOLD,PEARL,j*.15f),mix(GOLD,PEARL,j*.15f+.15f));
                    else soft(u,v,l,r,alpha(GOLD,e*.47f),alpha(GOLD,e*.55f));
                }
            }
        }
    }
}
