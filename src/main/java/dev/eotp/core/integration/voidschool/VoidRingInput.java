package dev.eotp.core.integration.voidschool;

import dev.eotp.core.EOTPCore;
import io.redspace.ironsspellbooks.network.casting.CancelCastPacket;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import io.redspace.ironsspellbooks.player.KeyMappings;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Release-only adapter: native Iron key handling selects and starts this continuous spell. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
public final class VoidRingInput {
    private static boolean cancelSent;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.getConnection()==null||!ClientMagicData.isCasting()
                ||(!VoidRingSpell.ID.toString().equals(ClientMagicData.getCastingSpellId())&&!VoidArsenalSpell.ID.toString().equals(ClientMagicData.getCastingSpellId())
                &&!AbyssStarfallSpell.ID.toString().equals(ClientMagicData.getCastingSpellId())
                &&!FuriosoSpell.ID.toString().equals(ClientMagicData.getCastingSpellId()))){cancelSent=false;return;}
        boolean down=KeyMappings.SPELLBOOK_CAST_ACTIVE_KEYMAP.isDown()||mc.options.keyUse.isDown()
                ||KeyMappings.QUICK_CAST_MAPPINGS.stream().anyMatch(key->key.isDown());
        if(!cancelSent&&(!down||mc.screen!=null||!mc.isWindowActive())){
            PacketDistributor.sendToServer(new CancelCastPacket(true));cancelSent=true;
        }
    }
}
