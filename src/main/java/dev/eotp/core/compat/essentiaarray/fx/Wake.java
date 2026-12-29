package dev.eotp.core.compat.essentiaarray.fx;

import org.joml.*;
import static org.lwjgl.opengl.GL33C.*;
/** No render assets are initialized unless a valid, in-view effect has positive weight. */
final class Wake {
    static int drawn,skipped,newInstances,retired,vertices,prepared;static int absent,peak;
    static Tides tides;
    static boolean wanted(int tier,boolean formed,boolean inView,float power,int selected,float strength){
        return tier==2&&formed&&inView&&selected>=0&&selected<55&&power>.0001f&&strength>.0001f;
    }
    static void hide(){
        skipped++;vertices=0;
        if(tides!=null&&++absent>=120) release();
    }
    static void release(){
        if(tides!=null){tides.dispose();tides=null;retired++;}absent=0;
    }
    static int overlay(Matrix4f view,Vector3f eye,Vector3f centre,Viewer.View c,Vector3f ink){
        if(!wanted(c.t,c.formed,c.inView,c.power,c.effect,c.energy)){
            hide();return Viewer.fx.color;
        }
        // Test against the actual frame volume. Avoid all mesh generation and buffer uploads offscreen.
        if(!view.testSphere(centre.x,centre.y,centre.z,16.4f)){
            hide();return Viewer.fx.color;
        }
        absent=0;
        if(tides==null){
            try{tides=new Tides();}catch(Exception ex){throw new IllegalStateException(ex);}
            newInstances++;
        }
        prepared++;
        int n=tides.draw(view,eye,centre,c,ink);vertices=n;
        peak=java.lang.Math.max(n,peak);
        if(n>0){drawn++;return Viewer.scene.color;}
        return Viewer.fx.color;
    }
}
