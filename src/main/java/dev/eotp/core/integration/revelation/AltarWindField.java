package dev.eotp.core.integration.revelation;

import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryStack;
import static org.lwjgl.opengl.GL33C.*;

/** Composites the seven authored wind shells into a single reusable premultiplied tile. */
final class AltarWindField implements AutoCloseable {
    static final int SIZE=320;
    private static final int COLUMNS=92, ROWS=54, INDEX_COUNT=COLUMNS*ROWS*6;
    private final String vertexSource, fragmentSource;
    private int program, array, indices, target, texture;
    private int timeUniform, passUniform, detailsUniform;
    private float previous=Float.NaN;

    AltarWindField(String vertexSource,String fragmentSource){
        this.vertexSource=vertexSource;
        this.fragmentSource=fragmentSource;
    }

    private static int compile(int type,String text){
        int id=glCreateShader(type);
        glShaderSource(id,text);
        glCompileShader(id);
        if(glGetShaderi(id,GL_COMPILE_STATUS)!=0)return id;
        String log=glGetShaderInfoLog(id);
        glDeleteShader(id);
        throw new IllegalStateException("Compiling altar wind: "+log);
    }

    private void initialize(){
        program=glCreateProgram();
        for(int kind:new int[]{GL_VERTEX_SHADER,GL_FRAGMENT_SHADER}){
            int id=compile(kind,kind==GL_VERTEX_SHADER?vertexSource:fragmentSource);
            glAttachShader(program,id);
            glDeleteShader(id);
        }
        glLinkProgram(program);
        if(glGetProgrami(program,GL_LINK_STATUS)==0)
            throw new IllegalStateException("Linking altar wind: "+glGetProgramInfoLog(program));
        timeUniform=glGetUniformLocation(program,"time");
        passUniform=glGetUniformLocation(program,"pass");
        detailsUniform=glGetUniformLocation(program,"details");

        short[] grid=new short[INDEX_COUNT];
        int n=0;
        for(int j=0;j<ROWS;j++)for(int i=0;i<COLUMNS;i++){
            int a=j*(COLUMNS+1)+i, b=a+1, c=a+COLUMNS+1;
            grid[n++]=(short)a; grid[n++]=(short)b; grid[n++]=(short)c;
            grid[n++]=(short)b; grid[n++]=(short)(c+1); grid[n++]=(short)c;
        }
        array=glGenVertexArrays();
        glBindVertexArray(array);
        indices=glGenBuffers();
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER,indices);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER,grid,GL_STATIC_DRAW);
        texture=glGenTextures();
        glBindTexture(GL_TEXTURE_2D,texture);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,SIZE,SIZE,0,GL_RGBA,GL_UNSIGNED_BYTE,(ByteBuffer)null);
        target=glGenFramebuffers();
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,target);
        glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,texture,0);
        if(glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)
            throw new IllegalStateException("Incomplete altar wind render target");
    }

    int sample(float time){
        if(time==previous)return texture;
        int fb=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING), oldProgram=glGetInteger(GL_CURRENT_PROGRAM);
        int oldArray=glGetInteger(GL_VERTEX_ARRAY_BINDING), oldTexture=glGetInteger(GL_TEXTURE_BINDING_2D);
        int unpack=glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING);
        int sr=glGetInteger(GL_BLEND_SRC_RGB), dr=glGetInteger(GL_BLEND_DST_RGB);
        int sa=glGetInteger(GL_BLEND_SRC_ALPHA), da=glGetInteger(GL_BLEND_DST_ALPHA);
        int rgbEq=glGetInteger(GL_BLEND_EQUATION_RGB), aEq=glGetInteger(GL_BLEND_EQUATION_ALPHA);
        int front=glGetInteger(GL_FRONT_FACE), cullFace=glGetInteger(GL_CULL_FACE_MODE);
        boolean blend=glIsEnabled(GL_BLEND), cull=glIsEnabled(GL_CULL_FACE);
        boolean depth=glIsEnabled(GL_DEPTH_TEST), scissor=glIsEnabled(GL_SCISSOR_TEST), srgb=glIsEnabled(GL_FRAMEBUFFER_SRGB);
        try(var stack=MemoryStack.stackPush()){
            var viewport=stack.mallocInt(4);
            var mask=stack.malloc(4);
            glGetIntegerv(GL_VIEWPORT,viewport);
            glGetBooleanv(GL_COLOR_WRITEMASK,mask);
            try{
                if(program==0){
                    glBindBuffer(GL_PIXEL_UNPACK_BUFFER,0);
                    initialize();
                }
                glBindFramebuffer(GL_DRAW_FRAMEBUFFER,target);
                glBindVertexArray(array);
                glUseProgram(program);
                glViewport(0,0,SIZE,SIZE);
                glColorMask(true,true,true,true);
                glDisable(GL_SCISSOR_TEST); glDisable(GL_FRAMEBUFFER_SRGB); glDisable(GL_DEPTH_TEST);
                glClearBufferfv(GL_COLOR,0,stack.floats(0,0,0,0));
                glEnable(GL_BLEND); glBlendEquation(GL_FUNC_ADD); glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
                glEnable(GL_CULL_FACE); glFrontFace(GL_CW);
                glUniform1f(timeUniform,time);
                glUniform1i(detailsUniform,0);
                for(int pass=0;pass<2;pass++){
                    glCullFace(pass==0?GL_FRONT:GL_BACK);
                    glUniform1i(passUniform,pass);
                    glDrawElementsInstanced(GL_TRIANGLES,INDEX_COUNT,GL_UNSIGNED_SHORT,0,7);
                }
                glDisable(GL_CULL_FACE);
                glUniform1i(detailsUniform,1);
                glDrawArraysInstanced(GL_TRIANGLE_STRIP,0,4,38);
                glUniform1i(detailsUniform,2);
                glDrawArraysInstanced(GL_TRIANGLE_STRIP,0,42,15);
                previous=time;
                return texture;
            }catch(RuntimeException ex){
                close();
                throw ex;
            }finally{
                glBindFramebuffer(GL_DRAW_FRAMEBUFFER,fb);
                glUseProgram(oldProgram); glBindVertexArray(oldArray);
                glBindTexture(GL_TEXTURE_2D,oldTexture);
                glBindBuffer(GL_PIXEL_UNPACK_BUFFER,unpack);
                glViewport(viewport.get(0),viewport.get(1),viewport.get(2),viewport.get(3));
                glColorMask(mask.get(0)!=0,mask.get(1)!=0,mask.get(2)!=0,mask.get(3)!=0);
                glBlendEquationSeparate(rgbEq,aEq); glBlendFuncSeparate(sr,dr,sa,da);
                glFrontFace(front); glCullFace(cullFace);
                restore(GL_BLEND,blend); restore(GL_CULL_FACE,cull); restore(GL_DEPTH_TEST,depth);
                restore(GL_SCISSOR_TEST,scissor); restore(GL_FRAMEBUFFER_SRGB,srgb);
            }
        }
    }

    private static void restore(int state,boolean enabled){
        if(enabled)glEnable(state);else glDisable(state);
    }

    @Override public void close(){
        if(target!=0)glDeleteFramebuffers(target);
        if(texture!=0)glDeleteTextures(texture);
        if(indices!=0)glDeleteBuffers(indices);
        if(array!=0)glDeleteVertexArrays(array);
        if(program!=0)glDeleteProgram(program);
        program=array=indices=target=texture=0;
        previous=Float.NaN;
    }
}
