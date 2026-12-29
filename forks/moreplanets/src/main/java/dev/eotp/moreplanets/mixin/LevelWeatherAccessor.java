package dev.eotp.moreplanets.mixin;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.WritableLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(Level.class)
public interface LevelWeatherAccessor {
 @org.spongepowered.asm.mixin.gen.Invoker("advanceDaytime") long moreplanets$advanceDaytime();
 @Mutable @Accessor("levelData") void moreplanets$setLevelData(WritableLevelData data);
}
