package dev.eotp.core.machine.laser;

import dev.eotp.core.EOTPCore;
import java.lang.ref.WeakReference;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;

@JeiPlugin
public final class LaserDrillJei implements IModPlugin {
    public static final RecipeType<RecipeHolder<LaserDrillRecipe>> TYPE =
            RecipeType.createRecipeHolderType(EOTPCore.id("fluid_laser_drill"));

    public ResourceLocation getPluginUid() { return EOTPCore.id("fluid_laser_drill_jei"); }

    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Page(registration.getJeiHelpers().getGuiHelper()));
    }

    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level != null) registration.addRecipes(TYPE,
                level.getRecipeManager().getAllRecipesFor(LaserDrillRecipe.TYPE.get()));
    }

    public static ItemStack machineIcon(){
        var stack=FluidLaserDrill.PILLAR_ITEM.toStack();
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,new net.minecraft.world.item.component.CustomModelData(146));
        stack.set(net.minecraft.core.component.DataComponents.ITEM_NAME,FluidLaserDrill.title());
        return stack;
    }

    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(machineIcon(), TYPE);
    }

    private static final class Page implements IRecipeCategory<RecipeHolder<LaserDrillRecipe>> {
        private final IDrawable arrow;
        private final IDrawable icon;
        // Several mobs can be on the same JEI page. Do not recreate them on every row or retain a level.
        private final java.util.Map<EntityType<?>, WeakReference<LivingEntity>> cached = new java.util.HashMap<>();
        private static final ResourceLocation PHANTOM = ResourceLocation.fromNamespaceAndPath("twilightforest","knight_phantom");

        Page(IGuiHelper gui) {
            arrow = gui.getRecipeArrow();
            icon = gui.createDrawableItemStack(machineIcon());
        }
        public RecipeType<RecipeHolder<LaserDrillRecipe>> getRecipeType() { return TYPE; }
        public Component getTitle() { return FluidLaserDrill.title(); }
        public IDrawable getIcon() { return icon; }
        public int getWidth() { return 124; }
        public int getHeight() { return 32; }

        public void setRecipe(IRecipeLayoutBuilder layout, RecipeHolder<LaserDrillRecipe> holder, IFocusGroup focuses) {
            var recipe = holder.value();
            var tag = recipe.lens().isPresent() ? recipe.lens().get().unwrapKey()
                    : java.util.Optional.of(LaserDrillStructure.GLASS);
            var blocks = BuiltInRegistries.BLOCK.getTagOrEmpty(LaserDrillStructure.GLASS);
            var items = java.util.stream.StreamSupport.stream(blocks.spliterator(),false)
                    .filter(h -> recipe.lens().isEmpty() || recipe.lens().get().contains(h))
                    .map(Holder::value).map(Block::asItem).filter(item -> item != Items.AIR).distinct()
                    .map(ItemStack::new).toList();
            var lens = layout.addSlot(RecipeIngredientRole.CATALYST, 46, 8).setSlotName("lens").setStandardSlotBackground();
            lens.addItemStacks(items);
            tag.ifPresent(key -> lens.addRichTooltipCallback((view,tip) -> {
                if (view.getTagKey().isEmpty()) {
                    tip.add(Component.literal("#" + key.location()));
                }
            }));

            var output = layout.addSlot(RecipeIngredientRole.OUTPUT, 100, 8)
                    .setStandardSlotBackground().setFluidRenderer(recipe.amount(), false, 16, 16);
            recipe.fluids().stream().distinct().forEach(fluid -> output.addFluidStack(fluid, recipe.amount()));
            output.addRichTooltipCallback((view, tooltip) -> view.getDisplayedIngredient(NeoForgeTypes.FLUID_STACK)
                    .ifPresent(stack -> {
                        long weight = recipe.fluids().stream().filter(f -> f == stack.getFluid()).count();
                        String chance = java.math.BigDecimal.valueOf(100L * weight).divide(
                                java.math.BigDecimal.valueOf(recipe.fluids().size()), 2, java.math.RoundingMode.HALF_UP)
                                .stripTrailingZeros().toPlainString();
                        tooltip.add(Component.translatable("jei.eotp_core.laser_drill_chance", chance + "%"));
                    }));
        }

        public void draw(RecipeHolder<LaserDrillRecipe> holder, IRecipeSlotsView slots, GuiGraphics graphics, double mx, double my) {
            if (holder.value().lens().isEmpty() || holder.value().lens().get().unwrapKey().isPresent()) {
                slots.findSlotByName("lens").filter(slot -> slot.getTagKey().isEmpty()).ifPresent(slot ->
                        graphics.blitSprite(ResourceLocation.fromNamespaceAndPath("jei","icons/tag_badge"),55,17,9,9));
            }
            arrow.draw(graphics,69,8);
            renderMob(graphics,holder.value().entity(),0,0,38,32);
        }
        private static void equip(LivingEntity preview, EquipmentSlot slot, String id) {
            BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("twilightforest", id))
                    .ifPresent(item -> preview.setItemSlot(slot, new ItemStack(item)));
        }
        private void renderMob(GuiGraphics graphics, EntityType<?> type, int x, int y, int width, int height) {
            var level = Minecraft.getInstance().level;
            if (level == null) return;
            var ref = cached.get(type);
            LivingEntity entity = ref == null ? null : ref.get();
            if (entity == null || entity.level() != level) {
                if (!(type.create(level) instanceof LivingEntity living)) return;
                if (PHANTOM.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type))) {
                    // The idle knight shows only equipment. EntityType.create skips finalizeSpawn.
                    // Dress this preview locally without inserting a mob or running any spawn hooks.
                    living.setSilent(true);
                    equip(living, EquipmentSlot.HEAD, "phantom_helmet");
                    equip(living, EquipmentSlot.CHEST, "phantom_chestplate");
                    equip(living, EquipmentSlot.MAINHAND, "knightmetal_sword");
                }
                cached.put(type, new WeakReference<>(living));
                entity = living;
            }
            int scale = Math.max(1, (int)Math.min((height-2)/Math.max(.5,entity.getBbHeight()),
                    (width-2)/(1.55*Math.max(.5,entity.getBbWidth()))));
            // JEI already clips its recipe area. Nested inventory-screen scissoring can omit the model.
            float yaw = 147.0f;
            entity.yBodyRotO = entity.yBodyRot = yaw;
            entity.yHeadRotO = entity.yHeadRot = yaw;
            entity.yRotO = yaw;
            entity.setYRot(yaw);
            var tilt = new org.joml.Quaternionf().rotationX(-0.10f);
            var rotation = new org.joml.Quaternionf().rotationZ((float) Math.PI).mul(tilt);
            InventoryScreen.renderEntityInInventory(graphics, x + width / 2f, y + height / 2f,
                    scale / entity.getScale(), new org.joml.Vector3f(0, entity.getBbHeight() / 2f, 0),
                    rotation, tilt, entity);
        }
    }
}
