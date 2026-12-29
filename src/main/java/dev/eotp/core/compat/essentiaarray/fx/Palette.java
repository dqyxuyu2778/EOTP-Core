package dev.eotp.core.compat.essentiaarray.fx;

import java.io.Reader;
import java.util.*;
import java.nio.file.*;
import com.google.gson.*;
import org.joml.Vector3f;
final class Palette {
    record Material(int index,String token,String rgb){}
    static final Material[] all;static final Map<String,Integer> byKey=new HashMap<>();static final int[] colors=new int[55];
    static {try(var r=new java.io.InputStreamReader(Objects.requireNonNull(Palette.class.getResourceAsStream("/assets/eotp_core/nexus/effects.json")),java.nio.charset.StandardCharsets.UTF_8)){
        all=new Gson().fromJson(r,Material[].class);
        if(all.length!=55) throw new IllegalArgumentException("registry count");
        for(Material a:all){
            if(byKey.put(a.token,a.index)!=null)throw new IllegalArgumentException(a.token);
            colors[a.index]=Integer.parseInt(a.rgb.substring(1),16);
        }
    }catch(Exception e){throw new ExceptionInInitializerError(e);}}
    static int key(String k){return byKey.getOrDefault(k,-1);}
    static Vector3f get(int k,float t){
        int c=k<0?0x9164bf:colors[k];
        if(k==50)c=java.awt.Color.HSBtoRGB(((int)(t*20)%240)/240f,.65f,1);
        return new Vector3f((c>>16&255)/255f,(c>>8&255)/255f,(c&255)/255f);
    }
}
