package dev.eotp.core.integration.voidschool;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Fixed frontal-view order and native-tick timing for the approved 120-gate array. */
final class VoidArsenalGeometry {
    static final int COLUMNS=20, ROWS=6, PORTAL_COUNT=COLUMNS*ROWS;
    static final int SHOTS_PER_VOLLEY=8, VOLLEY_CYCLE=PORTAL_COUNT/SHOTS_PER_VOLLEY;
    static final double HORIZONTAL_SPACING=2.10, VERTICAL_SPACING=1.65;
    static final float OPEN_TICKS=3.2f, FLASH_TICKS=6.8f, MUZZLE_TICKS=7.6f;
    // Bottom row is zero. Columns increase left -> right in the frontal view.
    static int openingDelay(int column,int row){return Math.round(1.7f*(column+row));}
    static double horizontal(int column){return (column-(COLUMNS-1)*.5)*HORIZONTAL_SPACING;}
    static double vertical(int row){return (row-(ROWS-1)*.5)*VERTICAL_SPACING;}
    static int flashColor(int column,int row){return Math.floorMod(column+(ROWS-1-row)*2,7);}
    static Quaternionf orientation(Vec3 direction){
        Vec3 d=direction.normalize();
        return d.lengthSqr()<1.0e-12?new Quaternionf():new Quaternionf().rotationTo(0,0,1,(float)d.x,(float)d.y,(float)d.z);
    }
    // Keep the original eight shots per native cast; distribute them over all 120 gates.
    static int slot(int volley,int shot){return shot*VOLLEY_CYCLE+Math.floorMod(volley,VOLLEY_CYCLE);}
    static int volleyTick(int wave){return ArsenalTempo.volleyTick(wave);}
    static int preFire(int shot){return ArsenalTempo.preFire(shot);}
    private VoidArsenalGeometry(){}
}
