package dev.eotp.core.integration.voidschool;
import org.junit.jupiter.api.Test;
import org.joml.Vector3f;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class VoidArsenalGeometryTest {
 @Test void apertureNormalPointsAtTargetInEveryWorldDirection(){
  for(var d:List.of(new Vec3(1,0,0),new Vec3(-1,0,0),new Vec3(0,1,0),new Vec3(0,-1,0),new Vec3(0,0,1),new Vec3(0,0,-1),new Vec3(5,-3,7),new Vec3(-8,4,-2))){
   var normal=new Vector3f(0,0,1).rotate(VoidArsenalGeometry.orientation(d));var expected=d.normalize();
   assertEquals(expected.x,normal.x,1e-6);assertEquals(expected.y,normal.y,1e-6);assertEquals(expected.z,normal.z,1e-6);
  }
 }
 @Test void weaponTipAndPortalNormalUseTheSameAxis(){
  var tip=new Vector3f(-1,1,0).normalize().rotateZ(-(float)Math.PI/4).rotateX((float)Math.PI/2);
  var direction=new Vec3(-4,-2,7);tip.rotate(VoidArsenalGeometry.orientation(direction));var expected=direction.normalize();
  assertEquals(expected.x,tip.x,1e-6);assertEquals(expected.y,tip.y,1e-6);assertEquals(expected.z,tip.z,1e-6);
  var zero=new Vector3f(0,0,1).rotate(VoidArsenalGeometry.orientation(Vec3.ZERO));assertEquals(new Vector3f(0,0,1),zero);
 }
 @Test void diagonalWaveHasNoRandomOrRowTimingAndFinishesNearTwoPointTwoSeconds(){
  assertEquals(0,VoidArsenalGeometry.openingDelay(0,0));
  assertEquals(41,VoidArsenalGeometry.openingDelay(19,5));
  for(int c=0;c<20;c++)for(int r=0;r<6;r++){
   if(c<19)assertTrue(VoidArsenalGeometry.openingDelay(c+1,r)>VoidArsenalGeometry.openingDelay(c,r));
   if(r<5)assertTrue(VoidArsenalGeometry.openingDelay(c,r+1)>VoidArsenalGeometry.openingDelay(c,r));
   if(c>0&&r<5)assertEquals(VoidArsenalGeometry.openingDelay(c,r),VoidArsenalGeometry.openingDelay(c-1,r+1));
  }
  assertEquals(2.21,(41+VoidArsenalGeometry.OPEN_TICKS)/20.0,.01);
 }
 @Test void fixedArrayMatchesApprovedFrontalViewAndSevenOpeningColors(){
  assertEquals(-19.95,VoidArsenalGeometry.horizontal(0),1e-8);
  assertEquals(19.95,VoidArsenalGeometry.horizontal(19),1e-8);
  assertEquals(-4.125,VoidArsenalGeometry.vertical(0),1e-8);
  assertEquals(4.125,VoidArsenalGeometry.vertical(5),1e-8);
  Set<Integer> colors=new HashSet<>();
  for(int c=0;c<20;c++)for(int r=0;r<6;r++)colors.add(VoidArsenalGeometry.flashColor(c,r));
  assertEquals(7,colors.size());
 }
 @Test void fifteenNativeVolleysCoverAll120GatesWithoutDuplicates(){
  Set<Integer> all=new HashSet<>();
  for(int volley=0;volley<15;volley++){Set<Integer> current=new HashSet<>();for(int row=0;row<8;row++){int slot=VoidArsenalGeometry.slot(volley,row);assertTrue(slot>=0&&slot<120);assertTrue(current.add(slot));assertTrue(all.add(slot));assertEquals(slot,VoidArsenalGeometry.slot(volley+15,row));}assertEquals(8,current.size());}
  assertEquals(120,all.size());
 }
}
