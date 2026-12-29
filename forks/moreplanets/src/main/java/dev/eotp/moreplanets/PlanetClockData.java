package dev.eotp.moreplanets;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.*;
/** Independent planetary clocks through NeoForge's native fractional-day/synchronization API. */
public class PlanetClockData extends DerivedLevelData {
 private final Clock clock;
 public static boolean owns(ServerLevel level){var id=level.dimension().location();return id.getNamespace().equals("moreplanets")&&java.util.Set.of("diona","chalos","nibiru","fronos","koentus").contains(id.getPath());}
 public PlanetClockData(ServerLevel level,ServerLevelData original){super(level.getServer().getWorldData(),original);float rate=switch(level.dimension().location().getPath()){case "diona"->.25F;case "chalos"->.5F;case "nibiru"->1F/6;case "koentus"->2F;default->1F;};clock=level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(()->new Clock(original.getDayTime(),rate),Clock::load,null),"moreplanets_clock");}
 @Override public long getDayTime(){return clock.time;}
 @Override public void setDayTime(long time){clock.time=time;clock.setDirty();}
 @Override public float getDayTimeFraction(){return clock.fraction;}
 @Override public void setDayTimeFraction(float f){clock.fraction=f;clock.setDirty();}
 @Override public float getDayTimePerTick(){return clock.rate;}
 @Override public void setDayTimePerTick(float rate){clock.rate=rate;clock.setDirty();}
 private static final class Clock extends SavedData {
  long time;float fraction,rate;Clock(long time,float rate){this.time=time;this.rate=rate;}
  static Clock load(CompoundTag tag,HolderLookup.Provider lookup){Clock c=new Clock(tag.getLong("DayTime"),tag.getFloat("DayTimePerTick"));c.fraction=tag.getFloat("DayTimeFraction");return c;}
  @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider lookup){tag.putLong("DayTime",time);tag.putFloat("DayTimePerTick",rate);tag.putFloat("DayTimeFraction",fraction);return tag;}
 }
}
