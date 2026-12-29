package dev.eotp.core.integration.revelation;

import com.mojang.blaze3d.pipeline.TextureTarget;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import java.io.*;
import static org.lwjgl.opengl.GL33C.*;

final class DirectorPlate implements AutoCloseable {
    private final int tier,count;
    private final float[][] track;
    private TextureTarget world;
    private int program,skyProgram,vao;
    private IOException skyFailure;
    private boolean captured;
    DirectorPlate(int tier) throws IOException{
        this.tier=tier;count=LiveRitual.END[tier]+63;
        var rm=Minecraft.getInstance().getResourceManager();String stem="bb_altar/"+RevelationAltar.METALS[tier];
        track=new float[count][11];
        try(var input=new DataInputStream(new BufferedInputStream(rm.open(EOTPCore.id(stem+".camera"))))){
            for(var row:track)for(int j=0;j<row.length;j++)row[j]=input.readFloat();
        }
    }
    float[] pose(float f){
        float[] r=new float[11];
        dev.eotp.core.client.fx.RiteCamera.evaluate(tier,track,f,r);
        return r;
    }
    LiveRitual.CameraPose camera(LiveRitual.Shot shot){
        float[] r=pose(shot.frame());
        Vec3 origin=shot.altar().add(0,-1.023,0);
        if(shot.frame()>=LiveRitual.END[tier]){
            float depart=shot.frame()-LiveRitual.END[tier],t=LiveRitual.ease(depart/55);
            var start=pose(LiveRitual.END[tier]);
            var eye=new Vec3(start[0],start[1],start[2]).lerp(new Vec3(-4,LiveRitual.heightForDeparture(shot)+1.023,-6),t);
            return new LiveRitual.CameraPose(origin.add(eye),start[3]+45*t,start[4]+(-89-start[4])*t,0);
        }
        return new LiveRitual.CameraPose(origin.add(r[0],r[1],r[2]),r[3],r[4],0);
    }
    void capture(net.neoforged.neoforge.client.event.RenderLevelStageEvent event){
        var src=Minecraft.getInstance().getMainRenderTarget();
        int read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        try{
            if(world==null)world=new TextureTarget(src.width,src.height,false,Minecraft.ON_OSX);
            if(world.width!=src.width||world.height!=src.height)world.resize(src.width,src.height,Minecraft.ON_OSX);
            // The sky and solids are already in the live framebuffer. Composite soft
            // halos against their actual scene depth before the final camera transform.
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,src.frameBufferId);
            AltarLights.draw(event,true);
            glBindFramebuffer(GL_READ_FRAMEBUFFER,src.frameBufferId);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,world.frameBufferId);
            glBlitFramebuffer(0,0,src.width,src.height,0,0,src.width,src.height,GL_COLOR_BUFFER_BIT,GL_NEAREST);
        }finally{
            glBindFramebuffer(GL_READ_FRAMEBUFFER,read);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);
        }
        captured=true;
    }
    private static final String VERTEX="""
        #version 150
        out vec2 uv;
        void main(){
            vec2 p=vec2((gl_VertexID<<1)&2, gl_VertexID&2);
            uv=p;
            gl_Position=vec4(p*2.-1.,0.,1.);
        }
        """;

    private static int shader(int type,String body) throws IOException{
        int id=glCreateShader(type);
        glShaderSource(id,body);
        glCompileShader(id);
        if(glGetShaderi(id,GL_COMPILE_STATUS)!=0)return id;
        String log=glGetShaderInfoLog(id);
        glDeleteShader(id);
        throw new IOException(log);
    }

    private static int link(String resource) throws IOException{
        String fragment;
        try(var input=Minecraft.getInstance().getResourceManager().open(EOTPCore.id("shaders/"+resource+".fsh"))){
            fragment=new String(input.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
        }
        if (fragment.contains("#moj_import <eotp_core:rt_corona.glsl>")) {
            try(var input=Minecraft.getInstance().getResourceManager().open(EOTPCore.id("shaders/include/rt_corona.glsl"))){
                fragment=fragment.replace("#moj_import <eotp_core:rt_corona.glsl>",new String(input.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
            }
        }
        int vert=shader(GL_VERTEX_SHADER,VERTEX), frag=0;
        try{
            frag=shader(GL_FRAGMENT_SHADER,fragment);
            int id=glCreateProgram();
            glAttachShader(id,vert);
            glAttachShader(id,frag);
            glLinkProgram(id);
            if(glGetProgrami(id,GL_LINK_STATUS)!=0)return id;
            String log=glGetProgramInfoLog(id);
            glDeleteProgram(id);
            throw new IOException(resource+": "+log);
        }finally{
            glDeleteShader(vert);
            if(frag!=0)glDeleteShader(frag);
        }
    }

    /** Both passes preserve the game's bindings, including on shader or GL failure. */
    private void fullscreen(int id,Runnable uniforms){
        int previous=glGetInteger(GL_CURRENT_PROGRAM),array=glGetInteger(GL_VERTEX_ARRAY_BINDING);
        boolean depth=glIsEnabled(GL_DEPTH_TEST),blend=glIsEnabled(GL_BLEND),cull=glIsEnabled(GL_CULL_FACE);
        try{
            if(vao==0)vao=glGenVertexArrays();
            glUseProgram(id);
            glBindVertexArray(vao);
            glDisable(GL_DEPTH_TEST);
            glDisable(GL_BLEND);
            glDisable(GL_CULL_FACE);
            uniforms.run();
            glDrawArrays(GL_TRIANGLES,0,3);
        }finally{
            glUseProgram(previous);
            glBindVertexArray(array);
            if(depth)glEnable(GL_DEPTH_TEST);
            if(blend)glEnable(GL_BLEND);
            if(cull)glEnable(GL_CULL_FACE);
        }
    }

    // The client draws the ritual sky first. The world's ordinary depth and translucent
    // passes then cover it, including leaves, glass, and the altar's own geometry.
    void drawSky(float frame){
        if(tier==0 || frame<5 || skyFailure!=null)return;
        try{
            if(skyProgram==0)skyProgram=link("ritual_sky");
        }catch(IOException ex){
            skyFailure=ex;
            return;
        }
        float[] r=pose(frame);
        double yaw=Math.toRadians(r[3]),pitch=Math.toRadians(r[4]);
        double sy=Math.sin(yaw),cy=Math.cos(yaw),sp=Math.sin(pitch),cp=Math.cos(pitch);
        double dx=-r[0],dy=LiveRitual.sunHeight(frame)-r[1],dz=-r[2];
        double horizontal=-sy*dx+cy*dz;
        var main=Minecraft.getInstance().getMainRenderTarget();
        fullscreen(skyProgram,()->{
            glUniform1i(glGetUniformLocation(skyProgram,"tier"),tier);
            glUniform1f(glGetUniformLocation(skyProgram,"viewHeight"),main.height);
            glUniform1i(glGetUniformLocation(skyProgram,"showSun"),frame>=101 && frame<LiveRitual.END[2]?1:0);
            glUniform1f(glGetUniformLocation(skyProgram,"time"),(frame-214)/30f);
            glUniform1f(glGetUniformLocation(skyProgram,"focal"),(float)(252./Math.tan(Math.toRadians(r[5]/2))));
            glUniform1f(glGetUniformLocation(skyProgram,"aspect"),(float)main.width/main.height);
            glUniform3f(glGetUniformLocation(skyProgram,"solar"),(float)(-cy*dx-sy*dz),
                    (float)(sp*horizontal+cp*dy),(float)(cp*horizontal-sp*dy));
        });
    }

    void draw(float frame) throws IOException{
        if(skyFailure!=null)throw skyFailure;
        if(!captured)return;
        if(program==0)program=link("ritual_composite");
        int active=glGetInteger(GL_ACTIVE_TEXTURE);
        glActiveTexture(GL_TEXTURE0);
        int previous=glGetInteger(GL_TEXTURE_BINDING_2D);
        try{
            float[] r=pose(frame);
            fullscreen(program,()->{
                glActiveTexture(GL_TEXTURE0);
                glBindTexture(GL_TEXTURE_2D,world.getColorTextureId());
                glUniform1i(glGetUniformLocation(program,"terrain"),0);
                glUniform3f(glGetUniformLocation(program,"crop"),r[6],r[7],r[8]);
                glUniform1f(glGetUniformLocation(program,"impact"),r[9]);
                glUniform1f(glGetUniformLocation(program,"sunShake"),r[10]);
                glUniform1i(glGetUniformLocation(program,"tier"),tier);
                glUniform1f(glGetUniformLocation(program,"aspect"),(float)world.width/world.height);
            });
        }finally{
            glActiveTexture(GL_TEXTURE0);
            glBindTexture(GL_TEXTURE_2D,previous);
            glActiveTexture(active);
        }
    }

    @Override public void close(){
        if(world!=null)world.destroyBuffers();
        if(program!=0)glDeleteProgram(program);
        if(skyProgram!=0)glDeleteProgram(skyProgram);
        if(vao!=0)glDeleteVertexArrays(vao);
    }
}
