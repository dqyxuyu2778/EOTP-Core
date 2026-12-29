package dev.eotp.core.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.state.BlockState;

final class PortWorkbench extends CraftingTableBlock {
    PortWorkbench(Properties properties) { super(properties); }

    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        var access = ContainerLevelAccess.create(level, pos);
        return new SimpleMenuProvider((id, inventory, owner) -> new CraftingMenu(id, inventory, access) {
            @Override
            public boolean stillValid(Player player) {
                return stillValid(access, player, PortWorkbench.this);
            }
        }, Component.translatable("container.crafting"));
    }
}
