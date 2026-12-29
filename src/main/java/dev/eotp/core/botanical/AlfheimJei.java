package dev.eotp.core.botanical;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import java.text.NumberFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import velrondevs.botania.api.state.BotaniaStateProperties;
import velrondevs.botania.api.state.enums.AlfheimPortalState;
import velrondevs.botania.client.gui.HUDHandler;
import velrondevs.botania.client.integration.jei.ElvenTradeRecipeCategory;
import velrondevs.botania.registry.BotaniaBlocks;

public final class AlfheimJei implements IRecipeCategory<RecipeHolder<AlfheimTrade>> {
    public static final RecipeType<RecipeHolder<AlfheimTrade>> TYPE = RecipeType.createRecipeHolderType(EOTPCore.id("elven_trade"));
    static final Map<GatewayStyle, RecipeType<RecipeHolder<AlfheimTrade>>> PAGES = new LinkedHashMap<>();
    static {
        for (var style : GatewayStyle.STYLES)
            PAGES.put(style, RecipeType.createRecipeHolderType(EOTPCore.id(style.name() + "_elven_trade")));
    }
    private final RecipeType<RecipeHolder<AlfheimTrade>> type;
    private final Component title;
    private final IDrawable icon;
    private final IDrawable overlay;
    private final ItemStack pylon = new ItemStack(BotaniaBlocks.naturaPylon);

    AlfheimJei(IGuiHelper helper, RecipeType<RecipeHolder<AlfheimTrade>> type) {
        this.type = type;
        var style = PAGES.entrySet().stream().filter(entry -> entry.getValue() == type)
                .map(Map.Entry::getKey).findFirst().orElse(null);
        if (style != null) {
            title = Component.translatable("jei.eotp_core.alfheim." + style.name());
            icon = new FrameIcon(style.plain());
        } else {
            var nativePage = new ElvenTradeRecipeCategory(helper);
            title = nativePage.getTitle();
            icon = nativePage.getIcon();
        }
        overlay = helper.createDrawable(ResourceLocation.parse("botania:textures/gui/elven_trade_overlay.png"),0,15,140,90);
    }

    // Route by the actual frame, not the recipe ID or ingredients. Tags may span other gates.
    static RecipeType<RecipeHolder<AlfheimTrade>> category(RecipeHolder<AlfheimTrade> holder) {
        var frame = holder.value().gate().frame();
        var style = GatewayStyle.find(material(frame.plain()),material(frame.glimmering()));
        return style == null ? TYPE : PAGES.get(style);
    }
    private static ResourceLocation material(PlatformRecipe.Support support) {
        var block = support.exact() != null ? support.exact().getBlock() : support.block();
        return block == null ? null : BuiltInRegistries.BLOCK.getKey(block);
    }

    // Use the same connected, lit model as the bottom-centre block in the gate preview.
    private record FrameIcon(ResourceLocation skin) implements IDrawable {
        @Override public int getWidth() { return 16; }
        @Override public int getHeight() { return 16; }

        @Override public void draw(GuiGraphics gui, int x, int y) {
            var frame = BuiltInRegistries.BLOCK.get(skin).defaultBlockState();
            var pose = gui.pose();
            gui.flush();
            pose.pushPose();
            try {
                pose.translate(x + 8, y + 8, 150);
                pose.scale(10.45f, -10.45f, 10.45f);
                pose.mulPose(Axis.XP.rotationDegrees(20f));
                pose.mulPose(Axis.YP.rotationDegrees(-28f));
                connectedCore(gui, frame, -.5f);
                gui.flush();
            } finally {
                pose.popPose();
            }
        }
    }

    private static void connectedCore(GuiGraphics gui, BlockState frame, float y) {
        var core = BotaniaBlocks.alfPortal.defaultBlockState()
                .setValue(BotaniaStateProperties.ALFPORTAL_STATE, AlfheimPortalState.ON_Z);
        block(gui, core, -.5f, y, -.5f, AlfheimCoreModel.preview(frame));
    }

    @Override public RecipeType<RecipeHolder<AlfheimTrade>> getRecipeType() { return type; }
    @Override public Component getTitle() { return title; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return 170; }
    // At Minecraft's 240px minimum logical height JEI retains only ~140px for the recipe.
    // Keep native item slots unscaled and share the same metrics with tooltip hit testing.
    private static boolean compact() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight() < 284;
    }
    @Override public int getHeight() { return compact() ? 136 : 177; }
    @Override public ResourceLocation getRegistryName(RecipeHolder<AlfheimTrade> holder) { return holder.id(); }

    private static Map<PlatformRecipe.Support,Integer> counts(AlfheimTrade trade) {
        var frame = trade.gate().frame();
        var result = new LinkedHashMap<PlatformRecipe.Support,Integer>();
        result.put(frame.plain(),8);
        result.merge(frame.glimmering(),3,Integer::sum);
        result.put(new PlatformRecipe.Support(null,BotaniaBlocks.alfPortal,null),1);
        return result;
    }
    private static int row(int size,int i) { return compact() ? 72 + (3-size)*9 + 19*i : 96 + (3-size)*10 + 21*i; }

    @Override public void setRecipe(IRecipeLayoutBuilder layout, RecipeHolder<AlfheimTrade> holder, IFocusGroup focus) {
        var recipe = holder.value();
        int n = 0;
        for (var in : recipe.getIngredients()) layout.addSlot(RecipeIngredientRole.INPUT,55+n++*18,0).addIngredients(in);
        n = 0;
        for (var out : recipe.getOutputs()) {
            layout.addSlot(RecipeIngredientRole.OUTPUT,(compact()?97:106)+n%2*20,(compact()?31:41)+n/2*20).addItemStack(out);
            ++n;
        }
        layout.addInvisibleIngredients(RecipeIngredientRole.CATALYST).addItemStack(pylon);
        layout.addInvisibleIngredients(RecipeIngredientRole.CATALYST).addItemStack(new ItemStack(BotaniaBlocks.manaPool));
        var mats = counts(recipe);
        n = 0;
        for (var key : mats.keySet()) {
            var items = PlatformJeiCategory.stacks(key);
            if (items.isEmpty()) continue;
            if (recipe.change().isEmpty())
                layout.addSlot(RecipeIngredientRole.CATALYST,128,row(mats.size(),n++)).addItemStacks(items);
            else layout.addInvisibleIngredients(RecipeIngredientRole.CATALYST).addItemStacks(items);
        }
        recipe.change().ifPresent(change -> {
            change.plain().ifPresent(s -> resultBlock(layout,s));
            change.glimmering().ifPresent(s -> resultBlock(layout,s));
        });
    }
    private static void resultBlock(IRecipeLayoutBuilder layout, BlockState state) {
        var item = state.getBlock().asItem().getDefaultInstance();
        if (!item.isEmpty()) layout.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(item);
    }
    @Override public void draw(RecipeHolder<AlfheimTrade> holder, IRecipeSlotsView slots, GuiGraphics gui, double mx,double my) {
        var recipe = holder.value();
        var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(recipe.gate().swirl());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        boolean small = compact();
        gui.pose().pushPose();
        if (small) {
            gui.pose().translate(12,0,0);
            gui.pose().scale(.8f,.8f,1f);
        }
        overlay.draw(gui,13,4);
        gui.blit(35,25,0,48,48,sprite);
        gui.pose().popPose();
        HUDHandler.renderManaBar(gui,34,getHeight()-7,0x0000ff,.75f,recipe.mana(),100000);
        RenderSystem.disableBlend();
        if (recipe.change().isPresent()) {
            diagram(gui,recipe,sprite,41,small?7.5f:9.4f,false);
            diagram(gui,recipe,sprite,126,small?7.5f:9.4f,true);
            PlatformJeiCategory.roman(gui,41,small?117:154,1);
            PlatformJeiCategory.roman(gui,126,small?117:154,2);
        } else {
            diagram(gui,recipe,sprite,55,small?9.4f:12.4f,false);
            var counts = counts(recipe);
            int i=0;
            for (int count : counts.values()) {
                int y = row(counts.size(),i)+5;
                PlatformJeiCategory.roman(gui,118,y,++i);
                gui.drawString(Minecraft.getInstance().font,Integer.toString(count),151,y,0xff434253,false);
            }
        }
    }

    private static BlockState display(AlfheimTrade recipe, boolean lit, boolean horizontal, boolean after) {
        if (after) {
            var changed = recipe.change().flatMap(c -> c.at(lit));
            if (changed.isPresent()) return changed.get();
        }
        var support = recipe.gate().frame().support(lit);
        if (support.exact()!=null) return support.exact();
        var block = support.block()!=null ? support.block() : Block.byItem(support.display().getItem());
        var state = block.defaultBlockState();
        return horizontal && state.hasProperty(RotatedPillarBlock.AXIS) ? state.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X) : state;
    }
    private void diagram(GuiGraphics gui, AlfheimTrade recipe, TextureAtlasSprite swirl, int x, float size, boolean after) {
        var pose = gui.pose();
        var mc = Minecraft.getInstance();
        gui.flush();
        pose.pushPose();
        try {
            pose.translate(x,compact()?98:126,60);
            pose.scale(size,-size,size);
            pose.mulPose(Axis.XP.rotationDegrees(14f));
            pose.mulPose(Axis.YP.rotationDegrees(-22f));
            for (var part : AlfheimFrame.PARTS) {
                var state = display(recipe,part.lit(),part.y()==0 || part.y()==4,after);
                block(gui,state,part.x()-.5f,part.y()-2.5f,-.5f,ModelData.EMPTY);
            }
            connectedCore(gui, display(recipe,false,true,after), -2.5f);
            int amount = Math.min(4,recipe.gate().count());
            for (int k=0; k<amount; ++k) {
                float px = (k%2 == 0 ? -3.45f : 3.45f);
                float pz = k<2 ? .45f : -1.4f;
                block(gui,BotaniaBlocks.manaPool.defaultBlockState(),px-.5f,-2.5f,pz-.5f,ModelData.EMPTY);
                pose.pushPose();
                pose.translate(px,-1.48f,pz);
                mc.getItemRenderer().renderStatic(pylon,ItemDisplayContext.NONE,LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                        pose,gui.bufferSource(),mc.level,0);
                pose.popPose();
            }
            gui.flush();
            pose.translate(-1.5,1.5,.05);
            pose.scale(1/16F,-1/16F,1/16F);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            gui.blit(0,0,0,48,48,swirl);
        } finally {
            gui.flush();
            pose.popPose();
            RenderSystem.disableBlend();
        }
    }

    private static void block(GuiGraphics gui,BlockState state,float x,float y,float z, ModelData data) {
        if (state.isAir()) return;
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(x,y,z);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state,pose,gui.bufferSource(),LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,data,null);
        pose.popPose();
    }
    @Override public void getTooltip(ITooltipBuilder tips, RecipeHolder<AlfheimTrade> holder,IRecipeSlotsView slots,double x,double y) {
        var recipe = holder.value();
        if (x>=34 && x<136 && y>=getHeight()-9 && y<getHeight()) {
            var format = NumberFormat.getIntegerInstance(Locale.ROOT);
            tips.add(Component.translatable("jei.eotp_core.alfheim.open",format.format(recipe.gate().opening())));
            tips.add(Component.translatable("jei.eotp_core.alfheim.trade",format.format(recipe.mana())));
            tips.add(Component.translatable("jei.eotp_core.alfheim.pylons",recipe.gate().count()));
            return;
        }
        if (y<(compact()?73:95) || y>getHeight()-14 || (x>109 && recipe.change().isEmpty())) return;
        boolean after = x>84 && recipe.change().isPresent();
        if (recipe.change().isPresent()) tips.add(Component.translatable(after ? "jei.eotp_core.alfheim.after" : "jei.eotp_core.alfheim.before"));
        var blocks = new LinkedHashMap<Block,Integer>();
        blocks.put(display(recipe,false,true,after).getBlock(),8);
        blocks.merge(display(recipe,true,false,after).getBlock(),3,Integer::sum);
        blocks.put(BotaniaBlocks.alfPortal,1);
        blocks.put(BotaniaBlocks.naturaPylon,recipe.gate().count());
        blocks.put(BotaniaBlocks.manaPool,recipe.gate().count());
        blocks.forEach((block,amount) -> {
            if (block != Blocks.AIR) tips.add(block.getName().append(" × "+amount));
        });
        for (var offset : recipe.gate().positions()) tips.add(Component.literal("("+offset.toShortString()+")"));
    }
}
