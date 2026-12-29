package dev.eotp.core.dimension.structure;
import dev.eotp.core.dimension.ForkContent;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.Optional;
import java.util.function.Supplier;

public final class EndVillageElement extends SinglePoolElement {
    private static final ForkContent.RegistryGroup<StructurePoolElementType<?>> TYPES=ForkContent.create(Registries.STRUCTURE_POOL_ELEMENT);
    private static final MapCodec<EndVillageElement> MAP=RecordCodecBuilder.mapCodec(i->i.group(
            templateCodec(),processorsCodec(),projectionCodec()).apply(i,EndVillageElement::new));
    private static final Supplier<StructurePoolElementType<EndVillageElement>> TYPE=TYPES.register("betterend/end_village_piece",()->()->MAP);
    private EndVillageElement(Either<ResourceLocation,StructureTemplate> template,Holder<StructureProcessorList> processors,StructureTemplatePool.Projection projection){
        super(template,processors,projection,Optional.empty());
    }
    @Override public boolean place(StructureTemplateManager manager,WorldGenLevel level,StructureManager structures,ChunkGenerator generator,
            BlockPos pos,BlockPos pivot,Rotation rotation,BoundingBox box,RandomSource random,LiquidSettings liquid,boolean keepJigsaw){
        return pos.getY()>=5 && (level.isEmptyBlock(pos.above(2))||level.isEmptyBlock(pos)) &&
                super.place(manager,level,structures,generator,pos,pivot,rotation,box,random,liquid,keepJigsaw);
    }
    @Override public StructurePoolElementType<?> getType(){return TYPE.get();}
    public static void register(IEventBus bus){TYPES.register(bus);}
}
