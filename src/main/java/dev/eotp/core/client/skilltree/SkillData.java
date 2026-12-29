package dev.eotp.core.client.skilltree;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.tslat.aoa3.client.player.ClientPlayerDataManager;
import net.tslat.aoa3.common.registration.AoARegistries;
import net.tslat.aoa3.common.networking.AoANetworking;
import net.tslat.aoa3.common.networking.packets.adventplayer.ToggleAoAAbilityPacket;
import net.tslat.aoa3.player.ability.AoAAbility;
import net.tslat.aoa3.util.PlayerUtil;
import java.util.*;

final class SkillData {
    static List<TreeData> read() {
        List<TreeData> result=new ArrayList<>();
        for(var skill:ClientPlayerDataManager.get().getSkills()) {
            if(skill.type()==null)continue;
            var id=AoARegistries.AOA_SKILLS.getKey(skill.type());
            if(id==null)continue;
            var icon=ResourceLocation.fromNamespaceAndPath("aoa3","textures/gui/aoaskill/"+id.getPath()+".png");
            int level=skill.getLevel(true);
            List<TreeData.Row> rows=new ArrayList<>();
            var abilities=skill.getAbilityMap().values().stream().sorted(Comparator.comparingInt(AoAAbility.Instance::getLevelReq)
                    .thenComparing(AoAAbility.Instance::getUniqueIdentifier)).toList();
            if(level>=100 && skill.getCycles()<10) {
                var cycle=TreeTab.text("add_cycle");
                rows.add(new TreeData.Row(cycle, TreeTab.text("cycles",skill.getCycles()),cycle,()->{
                    var client=net.minecraft.client.Minecraft.getInstance();
                    var parent=client.screen;
                    client.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(accepted->{
                        if(accepted) AoANetworking.sendToServer(new net.tslat.aoa3.common.networking.packets.AddSkillCyclePacket(skill.type()));
                        client.setScreen(parent);
                    },cycle,TreeTab.text("confirm_cycle",skill.getName())));
                }));
            }
            for(var ability:abilities) {
                String state=switch(ability.getListenerState()) {
                    case ACTIVE -> "enabled";
                    case MANUALLY_DISABLED -> "disabled";
                    default -> "locked";
                };
                Component label=Component.literal("Lv."+ability.getLevelReq()+"  ").append(ability.getName());
                Runnable toggle=state.equals("locked")?null:()->{
                    if(ability.onGuiClick(0,0)) AoANetworking.sendToServer(new ToggleAoAAbilityPacket(skill.type(),ability));
                };
                rows.add(new TreeData.Row(label,TreeTab.text(state),ability.getDescription(),toggle));
            }
            result.add(new TreeData(id.toString(),skill.getName(),level,skill.getXp(),PlayerUtil.getXpRequiredForNextLevel(level),
                    (g,x,y,size)->g.blit(icon,x,y,size,size,0,0,50,50,50,50),rows,TreeTab.text("cycles",skill.getCycles())));
        }
        result.sort(Comparator.comparing((TreeData d)->!d.id().endsWith(":hunter")).thenComparing(TreeData::id));
        return result;
    }
}
