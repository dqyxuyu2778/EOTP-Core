package dev.eotp.core.client.skilltree;

import net.jitl.client.knowledge.EnumKnowledge;
import net.jitl.core.init.internal.JDataAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import java.util.*;

final class KnowledgeData {
    private static final ResourceLocation ICONS=ResourceLocation.fromNamespaceAndPath("jitl","textures/gui/knowledge/knowledge_sprites.png");
    static List<TreeData> read() {
        var data=Minecraft.getInstance().player.getData(JDataAttachments.PLAYER_STATS);
        List<TreeData> result=new ArrayList<>();
        for(var realm:EnumKnowledge.values()) {
            int level=data.getLevel(realm);
            var name=TreeTab.text("realm."+realm.name().toLowerCase(Locale.ROOT));
            var rows=new ArrayList<TreeData.Row>();
            if(realm==EnumKnowledge.OVERWORLD) rows.add(new TreeData.Row(TreeTab.text("inner_key"),TreeTab.text("level",75),TreeTab.text("inner_key"),null));
            rows.add(new TreeData.Row(TreeTab.text("coins"),Component.literal(Integer.toString(data.getSentacoins())),TreeTab.text("coins"),null));
            result.add(new TreeData(realm.name(),name,level,data.getXP(realm),data.getLevelCapacity(level),
                    (g,x,y,size)->g.blit(ICONS,x,y,size,size,realm.getSpriteX(),realm.getSpriteY(),32,32,256,256),rows,
                    data.isCompleted(realm)?TreeTab.text("completed"):Component.empty()));
        }
        return result;
    }
}
