package dev.eotp.core.dimension.end;

import dev.eotp.core.dimension.ForkContent;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;

public final class VillageEquipment {
    private static void block(String id,Supplier<Block> factory){
        var block=ForkContent.BLOCKS.register("betterend/"+id,factory);
        ForkContent.ITEMS.registerSimpleBlockItem(block);
    }
    private static List<ResourceLocation> slots(String names){
        return Arrays.stream(names.split(" ")).map(n->n.startsWith("vanilla_")
                ? ResourceLocation.withDefaultNamespace("item/"+n.substring("vanilla_".length())) : ResourceLocation.parse("betterend:item/betterend/empty_slot_"+n)).toList();
    }
    private static void template(String name,String bases,String additions){
        String key="item.betterend.betterend/smithing_template."+name+".";
        ForkContent.ITEMS.register("betterend/"+name+"_smithing_template",()->new SmithingTemplateItem(
                Component.translatable(key+"applies_to"),Component.translatable(key+"ingredients"),
                Component.translatable("upgrade.betterend.betterend/"+name),Component.translatable(key+"base_slot_description"),
                Component.translatable(key+"additions_slot_description"),slots(bases),slots(additions)));
    }
    public static void register(){
        for (String metal:List.of("thallasium","terminite")){
            block(metal+"_door",()->new DoorBlock(BlockSetType.IRON,Properties.ofFullCopy(Blocks.IRON_DOOR)));
            block(metal+"_plate",()->new PressurePlateBlock(BlockSetType.IRON,Properties.ofFullCopy(Blocks.IRON_BLOCK).noCollission().strength(.5F)));
        }
        block("thallasium_trapdoor",()->new TrapDoorBlock(BlockSetType.IRON,Properties.ofFullCopy(Blocks.IRON_TRAPDOOR)));
        block("terminite_chain",()->new ChainBlock(Properties.ofFullCopy(Blocks.CHAIN)));
        for(String metal:List.of("iron","gold","thallasium","terminite"))block(metal+"_chandelier",()->new ChandelierBlock(Blocks.IRON_BLOCK));
        block("menger_sponge",MengerSpongeBlock::new);
        block("flavolite_runed",()->new RunedFlavolite(false));
        block("flavolite_runed_eternal",()->new RunedFlavolite(true));
        block("respawn_obelisk",RespawnObeliskBlock::new);
        String heads="hammer_head pickaxe_head axe_head hoe_head shovel_head";
        template("handle_attachment",heads,"stick");
        template("leather_handle_attachment",heads,"handle");
        template("tool_assembly","sword_blade","sword_handle");
        template("plate_upgrade","vanilla_empty_armor_slot_helmet vanilla_empty_armor_slot_chestplate vanilla_empty_armor_slot_leggings vanilla_empty_armor_slot_boots","plate");
        template("thallasium_upgrade","stick","vanilla_empty_slot_ingot");
        template("terminite_upgrade","anvil stick","vanilla_empty_slot_ingot");
        template("aeternium_upgrade","anvil elytra","vanilla_empty_slot_ingot");
        template("netherite_upgrade","hammer","vanilla_empty_slot_ingot");
    }
}
