package dev.eotp.core.dimension.end;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@EventBusSubscriber(modid="betterend", value=Dist.CLIENT, bus=EventBusSubscriber.Bus.MOD)
public final class PetalColors {
    private static final int[] AURORA = {0xf74da1,0x78b8ff,0x78ffa8,0xf33aff};
    private static int aurora(BlockPos pos) {
        double phase = pos == null ? 0 : ((long)pos.getX()+pos.getY()+pos.getZ())*.1;
        int index = Mth.floor(phase);
        int a=AURORA[index&3], b=AURORA[(index+1)&3], color=0;
        for(int shift=0;shift<=16;shift+=8) {
            color |= Mth.floor(Mth.lerp(phase-index,(a>>shift)&255,(b>>shift)&255)) << shift;
        }
        return 0xff000000 | color;
    }
    @SubscribeEvent public static void block(RegisterColorHandlersEvent.Block event) {
        PetalAndLamp.TINTS.forEach((holder,tint) -> event.register((state,world,pos,index) ->
                tint == PetalAndLamp.AURORA ? aurora(pos) : 0xff000000|tint, holder.get()));
    }
    @SubscribeEvent public static void item(RegisterColorHandlersEvent.Item event) {
        PetalAndLamp.TINTS.forEach((holder,tint) -> event.register((stack,index) ->
                0xff000000 | (tint == PetalAndLamp.AURORA ? AURORA[3] : tint), holder.get()));
    }
}
