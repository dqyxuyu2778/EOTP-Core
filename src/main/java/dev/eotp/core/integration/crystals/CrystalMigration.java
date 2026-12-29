package dev.eotp.core.integration.crystals;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.level.ChunkEvent;

final class CrystalMigration {
    static void load(ChunkEvent.Load event){
        if(!(event.getLevel() instanceof ServerLevel level)||!(event.getChunk() instanceof LevelChunk chunk))return;
        // The same palette test also finds cola already placed in existing saves.
        var sections=chunk.getSections();
        for(int i=0;i<sections.length;i++){
            var section=sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(s -> s.getBlock() instanceof RadiationMother || CrystalTypes.retired(s))) continue;
            int y0=chunk.getSectionYFromSectionIndex(i)<<4;
            for(int y=0;y<16;y++)for(int z=0;z<16;z++)for(int x=0;x<16;x++){
                var old=section.getBlockState(x,y,z);var replacement=CrystalTypes.replacement(old);
                if (replacement.getBlock() instanceof RadiationMother mother)
                    mother.watch(level,chunk.getPos().getBlockAt(x,y0+y,z));
                if(old!=replacement){
                    var pos=new BlockPos(chunk.getPos().getMinBlockX()+x,y0+y,chunk.getPos().getMinBlockZ()+z);
                    // Do not request neighbouring chunks while the current chunk is being promoted.
                    section.setBlockState(x,y,z,replacement);
                    chunk.setUnsaved(true);
                    if(old.getLightEmission(level,pos)!=replacement.getLightEmission(level,pos))level.getLightEngine().checkBlock(pos);
                }
            }
        }
    }
}
