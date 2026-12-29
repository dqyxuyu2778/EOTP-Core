package dev.eotp.moreplanets.mixin;
import dev.eotp.moreplanets.*;import net.minecraft.server.level.ServerLevel;import net.minecraft.world.level.storage.*;import net.minecraft.world.level.chunk.LevelChunk;import net.minecraft.core.BlockPos;import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ServerLevel.class)
public abstract class ServerLevelWeatherMixin {
 @Shadow @Final @Mutable private ServerLevelData serverLevelData;
 @Shadow @Final private boolean tickTime;
 @Shadow protected abstract BlockPos findLightningTargetAround(BlockPos pos);
 @Inject(method="<init>",at=@At("RETURN"))private void moreplanets$weatherData(CallbackInfo ci){ServerLevel level=(ServerLevel)(Object)this;if(PlanetClockData.owns(level)){var data=PlanetWeather.nibiru(level)?new NibiruLevelData(level,serverLevelData):new PlanetClockData(level,serverLevelData);serverLevelData=data;((LevelWeatherAccessor)level).moreplanets$setLevelData(data);level.setRainLevel(data.isRaining()?1:0);level.setThunderLevel(data.isThundering()?1:0);}}
 @Inject(method="tickTime",at=@At("TAIL"))private void moreplanets$advancePlanetClock(CallbackInfo ci){ServerLevel level=(ServerLevel)(Object)this;if(!tickTime&&PlanetClockData.owns(level)&&level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DAYLIGHT))level.setDayTime(level.getDayTime()+((LevelWeatherAccessor)level).moreplanets$advanceDaytime());}
 @Inject(method="tickChunk",at=@At("HEAD"))private void moreplanets$weatherChunk(LevelChunk chunk,int randomTicks,CallbackInfo ci){PlanetWeather.tickChunk((ServerLevel)(Object)this,chunk,this::findLightningTargetAround);}
 @Redirect(method="tickChunk",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;isThundering()Z"))private boolean moreplanets$replaceThunder(ServerLevel level){return !PlanetWeather.nibiru(level)&&level.isThundering();}
 @Inject(method="tickPrecipitation",at=@At("HEAD"),cancellable=true)private void moreplanets$replaceSnow(BlockPos pos,CallbackInfo ci){if(PlanetWeather.nibiru((ServerLevel)(Object)this))ci.cancel();}
}
