package dev.eotp.moreplanets;
import dev.eotp.moreplanets.world.noise.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Original Diona/Koentus crater centres, radius weights and quartic bowl profile. Modern terrain remains native. */
public final class PlanetCraters extends Feature<NoneFeatureConfiguration>{
 private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,"moreplanets");
 private static final java.util.Map<Long,GradientNoise> NOISE=new java.util.concurrent.ConcurrentHashMap<>();
 PlanetCraters(){super(NoneFeatureConfiguration.CODEC);}public static void register(IEventBus bus){FEATURES.register("planet_craters",PlanetCraters::new);FEATURES.register(bus);}
 private static GradientNoise noise(long seed){return NOISE.computeIfAbsent(seed,s->{var r=new java.util.Random(s);r.nextLong();r.nextLong();r.nextLong();var n=new GradientNoise(r.nextLong(),1,.25F);n.setFrequencyAll(.02F);return n;});}
 private static double point(int x,int z){int n=x+z*57;n=n<<13^n;return 1-(n*(n*n*15731+789221)+1376312589&0x7fffffff)/1073741824D;}
 @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){var chunk=new ChunkPos(c.origin());var noise=noise(c.level().getSeed());for(int cx=chunk.x-2;cx<=chunk.x+2;cx++)for(int cz=chunk.z-2;cz<=chunk.z+2;cz++)for(int x=0;x<16;x++)for(int z=0;z<16;z++){
  if(Math.abs(point(cx*16+x,(cz*16+z)*1000))>=noise.evalNoise(x*16+x,cz*16+z)/300)continue;var random=new java.util.Random(cx*16L+x+(cz*16L+z)*5000);var size=EnumCraterSize.sizeArray[random.nextInt(EnumCraterSize.sizeArray.length)];bowl(c.level(),cx*16+x,cz*16+z,chunk,random.nextInt(size.MAX_SIZE-size.MIN_SIZE)+size.MIN_SIZE);
 }return true;}
 private static void bowl(WorldGenLevel level,int craterX,int craterZ,ChunkPos chunk,int radius){for(int x=0;x<16;x++)for(int z=0;z<16;z++){double dx=craterX-(chunk.getMinBlockX()+x),dz=craterZ-(chunk.getMinBlockZ()+z);if(dx*dx+dz*dz>=radius*radius)continue;dx/=radius;dz/=radius;double square=dx*dx+dz*dz,depth=5-square*square*6;int removed=0;for(int y=127;y>0;y--){BlockPos p=new BlockPos(chunk.getMinBlockX()+x,y,chunk.getMinBlockZ()+z);if(!level.isEmptyBlock(p)&&removed<=depth){level.setBlock(p,Blocks.AIR.defaultBlockState(),2);removed++;}if(removed>depth)break;}}}
}
