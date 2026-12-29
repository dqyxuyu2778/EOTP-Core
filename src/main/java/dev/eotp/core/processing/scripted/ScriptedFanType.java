package dev.eotp.core.processing.scripted;
import com.chinaex123.create_more_catalysts.processing.fans.FanCommonType;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
public final class ScriptedFanType extends FanCommonType {
    private final FanDefinition definition;
    public ScriptedFanType(FanDefinition d) { super(d.recipes); definition = d; }
    private ParticleOptions particle() {
        var type = BuiltInRegistries.PARTICLE_TYPE.get(definition.particle);
        if (type instanceof ParticleOptions options) return options;
        throw new IllegalArgumentException("Fan particle must be a registered simple particle: " + definition.particle);
    }
    @Override protected boolean isFanProcessingEnabled() { return true; }
    @Override public boolean isValidAt(Level level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return definition.catalystTag != null ? state.is(TagKey.create(Registries.BLOCK, definition.catalystTag)) : BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(definition.catalyst);
    }
    @Override public int getPriority() { return definition.priority; }
    @Override public void spawnProcessingParticles(Level level, Vec3 pos) { spawnDustWithParticle(level, pos, definition.lightColor, particle()); }
    @Override public void morphAirFlow(FanProcessingType.AirFlowParticleAccess access, RandomSource random) { morphStandardAirFlow(access, random, definition.darkColor, definition.lightColor, definition.particleChance, particle()); }
    @Override protected void affectLivingEntity(LivingEntity entity, Level level) {}
}
