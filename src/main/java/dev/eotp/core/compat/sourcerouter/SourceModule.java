package dev.eotp.core.compat.sourcerouter;

import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import me.desht.modularrouters.client.render.area.IPositionProvider;
import me.desht.modularrouters.client.util.TintColor;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.core.*;
import me.desht.modularrouters.item.module.*;
import me.desht.modularrouters.logic.compiled.CompiledDistributorModule.DistributorSettings;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import java.util.List;

public class SourceModule extends ModuleItem implements ITargetedModule, IPositionProvider {
    private static final TintColor SOURCE = new TintColor(174, 104, 228);
    public SourceModule() {
        super(ModItems.moduleProps().component(ModDataComponents.DISTRIBUTOR_SETTINGS, DistributorSettings.DEFAULT),
                CompiledSourceModule::new);
    }
    @Override public TintColor getItemTint() { return SOURCE; }
    @Override public int getRenderColor(int ignored) { return 0x99bf70ee; }
    @Override public boolean isValidTarget(UseOnContext context) {
        return context.getLevel().getCapability(CapabilityRegistry.SOURCE_CAPABILITY,
                context.getClickedPos(),context.getClickedFace()) != null;
    }
    @Override public boolean isRangeLimited() { return false; }
    @Override public boolean canOperateInDimension(ResourceKey<Level> dimension) {
        return ((SenderModule3)ModItems.SENDER_MODULE_3.get()).canOperateInDimension(dimension);
    }
    @Override public MenuType<? extends ModuleMenu> getMenuType() { return ModMenuTypes.ENERGY_DISTRIBUTOR_MENU.get(); }
    @Override public int getEnergyCost(ItemStack stack) {
        return ((ModuleItem)ModItems.SENDER_MODULE_3.get()).getEnergyCost(stack);
    }
    @Override protected void addSettingsInformation(ItemStack stack,List<Component> lines) {
        super.addSettingsInformation(stack,lines);
        var settings=stack.getOrDefault(ModDataComponents.DISTRIBUTOR_SETTINGS,DistributorSettings.DEFAULT);
        lines.add(Component.translatable(settings.direction().getTranslationKey()));
        if(this instanceof Distributor) lines.add(Component.translatable(settings.strategy().getTranslationKey()));
        lines.add(Component.translatable("tooltip.eotp_core.router_source_jar"));
    }

    public static final class Distributor extends SourceModule implements IRangedModule {
        private DistributorModule original() { return (DistributorModule)ModItems.DISTRIBUTOR_MODULE.get(); }
        @Override public boolean isRangeLimited() { return true; }
        @Override public boolean canOperateInDimension(ResourceKey<Level> dimension) { return original().canOperateInDimension(dimension); }
        @Override public int getBaseRange() { return original().getBaseRange(); }
        @Override public int getHardMaxRange() { return original().getHardMaxRange(); }
        @Override public int getMaxTargets() { return original().getMaxTargets(); }
        @Override public int getEnergyCost(ItemStack stack) { return original().getEnergyCost(stack); }
        @Override public MenuType<? extends ModuleMenu> getMenuType() { return original().getMenuType(); }
    }
}
