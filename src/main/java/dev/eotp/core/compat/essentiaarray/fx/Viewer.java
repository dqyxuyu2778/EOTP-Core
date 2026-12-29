package dev.eotp.core.compat.essentiaarray.fx;

import static org.lwjgl.opengl.GL33C.*;
import org.lwjgl.BufferUtils;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.nio.*;
import java.io.*;
import java.util.*;
import static java.lang.Math.*;

public final class Viewer {
 static int W,H,emptyVAO,field,finish,blur;
 static final class Target {
  int w,h,fbo,color,z;
  Target(int iw,int ih,boolean depth,boolean raw){
   w=iw;h=ih;fbo=glGenFramebuffers();glBindFramebuffer(GL_FRAMEBUFFER,fbo);
   color=add(raw?GL_RGBA8:GL_RGBA16F,GL_RGBA,GL_COLOR_ATTACHMENT0,GL_LINEAR);
   if(depth)z=add(GL_DEPTH_COMPONENT32F,GL_DEPTH_COMPONENT,GL_DEPTH_ATTACHMENT,GL_NEAREST);
   if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE){close();throw new IllegalStateException("Nexus framebuffer");}
  }
  int add(int fmt,int kind,int at,int filter){
   int t=glGenTextures();glBindTexture(GL_TEXTURE_2D,t);glTexImage2D(GL_TEXTURE_2D,0,fmt,w,h,0,kind,GL_FLOAT,0L);
   glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,filter);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,filter);
   glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
   glFramebufferTexture2D(GL_FRAMEBUFFER,at,GL_TEXTURE_2D,t,0);return t;
  }
  void close(){glDeleteTextures(color);if(z!=0)glDeleteTextures(z);glDeleteFramebuffers(fbo);}
  void use(){glBindFramebuffer(GL_FRAMEBUFFER,fbo);glViewport(0,0,w,h);}
 }
 static Target scene,fx,result;
 static Target[] bloom;
 static int noise,spark,depth,sceneIdle;
 public static int resource(String token){return Palette.key(token);}
 static String source(String name)throws IOException {
  try(var stream=Viewer.class.getResourceAsStream("/assets/eotp_core/nexus/"+name)){
   if(stream==null)throw new IOException("Missing nexus shader "+name);
   return new String(stream.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
  }
 }
 static int shader(String file,int type)throws IOException {
  String text=source(file).replace("#include COMMON",source("common.glsl"));
  int sh=glCreateShader(type);glShaderSource(sh,text);glCompileShader(sh);
  if(glGetShaderi(sh,GL_COMPILE_STATUS)==0){
   String log=glGetShaderInfoLog(sh);glDeleteShader(sh);throw new IOException(file+" "+log);
  }
  return sh;
 }
 static int program(String vs,String fs)throws IOException {
  int p=glCreateProgram(),v=0,f=0;
  try{
   v=shader(vs,GL_VERTEX_SHADER);f=shader(fs,GL_FRAGMENT_SHADER);
   glAttachShader(p,v);glAttachShader(p,f);glLinkProgram(p);
   if(glGetProgrami(p,GL_LINK_STATUS)==0)throw new IOException(glGetProgramInfoLog(p));
   return p;
  }catch(IOException e){glDeleteProgram(p);throw e;}
  finally{if(v!=0)glDeleteShader(v);if(f!=0)glDeleteShader(f);}
 }
 static int active;static Map<String,Integer> uniforms=new HashMap<>();
 static void run(int p){active=p;glUseProgram(p);}
 static int id(String k){return uniforms.computeIfAbsent(active+":"+k,ignored->glGetUniformLocation(active,k));}
 static void u(String k,int v){glUniform1i(id(k),v);}
 static void u(String k,float v){glUniform1f(id(k),v);}
 static void u(String k,Vector3f v){glUniform3f(id(k),v.x,v.y,v.z);}
 static void u(String k,Matrix4f m){glUniformMatrix4fv(id(k),false,m.get(new float[16]));}
 static void tex(String k,int v,int t){glActiveTexture(GL_TEXTURE0+v);glBindTexture(GL_TEXTURE_2D,t);u(k,v);}
 static void tri(){glBindVertexArray(emptyVAO);glDrawArrays(GL_TRIANGLES,0,3);}
 static int image(int w,int h,byte[] bytes,boolean linear,boolean repeat){
  int t=glGenTextures();glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,t);
  ByteBuffer buf=BufferUtils.createByteBuffer(bytes.length);buf.put(bytes).flip();
  glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,buf);
  glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,linear?GL_LINEAR:GL_NEAREST);
  glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,linear?GL_LINEAR_MIPMAP_LINEAR:GL_NEAREST_MIPMAP_LINEAR);
  for(int d:new int[]{GL_TEXTURE_WRAP_S,GL_TEXTURE_WRAP_T})glTexParameteri(GL_TEXTURE_2D,d,repeat?GL_REPEAT:GL_CLAMP_TO_EDGE);
  glGenerateMipmap(GL_TEXTURE_2D);return t;
 }
 private static void resize(int width,int height)throws IOException{
  if(emptyVAO==0){
   emptyVAO=glGenVertexArrays();
   spark=program("shard.vert","shard.frag");
   field=program("screen.vert","field.frag");
   finish=program("screen.vert","finish.frag");
   blur=program("screen.vert","blur.frag");
   byte[] data=new byte[512*512*4];new Random(218771).nextBytes(data);noise=image(512,512,data,true,true);
  }
  if(W==width&&H==height)return;
  closeTargets();
  W=width;H=height;
  fx=new Target(W,H,false,false);result=new Target(W,H,false,true);
  bloom=new Target[6];
  for(int i=0;i<bloom.length;i++)bloom[i]=new Target(max(2,W>>(i+1)),max(2,H>>(i+1)),false,false);
 }
 private static void closeTargets(){
  if(scene!=null)scene.close();
  if(fx!=null)fx.close();
  if(result!=null)result.close();
  if(bloom!=null)for(var b:bloom)if(b!=null)b.close();
  sceneIdle=0;scene=fx=result=null;bloom=null;W=H=0;
 }
 public static void release(){
  Wake.release();closeTargets();
  for(int p:new int[]{spark,field,finish,blur})if(p!=0)glDeleteProgram(p);
  if(emptyVAO!=0)glDeleteVertexArrays(emptyVAO);
  if(noise!=0)glDeleteTextures(noise);
  noise=emptyVAO=spark=field=finish=blur=0;uniforms.clear();
 }
 static Vector3f palette(int k,float time){return Palette.get(k,time);}
 static float ease(float a){a=max(0,min(1,a));return a*a*(3-2*a);}
 static final class View {
  boolean inView=true, formed=true;int t=2,effect=-1;float time=0,on=1,power=1,day=.5f;
  float energy=1;Vector3f tint;
  void tickColours(int... ids){
   if(ids.length==0){effect=-1;energy=0;tint=palette(-1,time);return;}
   float s=time;int curr=ids[(int)floor(s)%ids.length],next=ids[(int)(floor(s)+1)%ids.length];float mix=ease(((s-(float)floor(s))-.4f)/.6f);
   effect=mix>.5?next:curr;
   energy=curr<0?0:curr==next?1:mix>.5f?ease((mix-.5f)*2):1-ease(mix*2);
   tint=palette(curr,time).lerp(palette(next,time),mix);
  }
 }
 /** Caller supplies the current world colour/depth attachments and preserves GL state. */
 public static void render(int width,int height,int original,int z,int framebuffer,int tier,float time,int[] ids,
                           Matrix4f VP,Vector3f eye)throws IOException{
  glDisable(GL_BLEND);glDisable(GL_DEPTH_TEST);glDisable(GL_SCISSOR_TEST);
  glColorMask(true,true,true,true);glBlendEquation(GL_FUNC_ADD);
  glActiveTexture(GL_TEXTURE0);resize(width,height);
  depth=z;
  View c=new View();c.t=tier;c.time=time;c.tickColours(ids);
  int radius=tier==1?10:16;
  float cy=tier==1?10f:15.5f;
  var inv=new Matrix4f(VP).invert();var center=new Vector3f(0,cy,0);Vector3f tint=c.tint!=null?c.tint:palette(c.effect,c.time);
  Vector3f accent=c.t==2?new Vector3f(.63f,.29f,1):new Vector3f(.06f,.78f,1);
  fx.use();glDisable(GL_CULL_FACE);glDisable(GL_DEPTH_TEST);
  run(field);tex("world",0,original);tex("depthMap",1,depth);tex("noiseTex",2,noise);
  u("vp",VP);u("inv",inv);u("eye",eye);u("center",center);u("day",c.day);u("accent",accent);u("ink",tint);u("time",c.time);u("online",c.on);
  u("power",c.power);u("energy",c.energy);u("radius",(float)radius);u("effect",c.effect);u("tier",c.t);
  tri();
  if(c.power>.001){
   glEnable(GL_BLEND);glBlendFuncSeparate(GL_DST_ALPHA,GL_ONE,GL_ZERO,GL_ONE);
   run(spark);u("vp",VP);u("inv",inv);u("center",center);u("eye",eye);u("ink",tint);u("accent",accent);
   u("time",c.time);u("effect",c.effect);u("power",c.power);u("tier",c.t);u("radius",(float)radius);
   u("energy",c.energy);glUniform2f(id("viewport"),(float)W,(float)H);tex("depthMap",0,depth);
   glBindVertexArray(emptyVAO);glDrawArrays(GL_TRIANGLES,0,6*910);
   glDisable(GL_BLEND);
  }
  if(c.t==2&&c.effect>=0&&c.energy>.0001f){
   sceneIdle=0;
   if(scene==null)scene=new Target(W,H,true,false);
  }else if(scene!=null && ++sceneIdle>=120){
   scene.close();scene=null;sceneIdle=0;
  }
  int working=Wake.overlay(VP,eye,center,c,tint);
  run(blur);tex("original",1,original);for(int i=0;i<6;i++){bloom[i].use();u("first",i==0?1:0);tex("feed",0,i==0?working:bloom[i-1].color);tri();}
  result.use();run(finish);u("scale",1);tex("original",7,original);tex("screen",0,working);for(int i=0;i<6;i++)tex("b"+i,i+1,bloom[i].color);tri();
  glBindFramebuffer(GL_READ_FRAMEBUFFER,result.fbo);
  glBindFramebuffer(GL_DRAW_FRAMEBUFFER,framebuffer);
  glBlitFramebuffer(0,0,W,H,0,0,W,H,GL_COLOR_BUFFER_BIT,GL_NEAREST);
 }
}
