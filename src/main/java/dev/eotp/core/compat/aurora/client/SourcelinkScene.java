package dev.eotp.core.compat.aurora.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import java.lang.ref.WeakReference;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Small client-only Ponder scenes, isolated from the real world. No scene runs a server tick. */
final class SourcelinkScene {
    private final Map<SourcelinkPage, WeakReference<Stage>> stages = new EnumMap<>(SourcelinkPage.class);

    void draw(GuiGraphics g, SourcelinkPage page, int time, int height, IRecipeSlotsView slots) {
        Stage stage = null;
        if (page.ponder()) {
            Level level = Minecraft.getInstance().level;
            if (level == null) return;
            var ref = stages.get(page);
            stage = ref == null ? null : ref.get();
            if (stage == null || stage.source != level) {
                stage = new Stage(level);
                stages.put(page, new WeakReference<>(stage));
            }
        }
        var p = g.pose();
        g.flush();
        p.pushPose();
        try {
            p.translate(0,height/2,0);
            var paint = new Canvas(g, stage, slots, page == SourcelinkPage.CELEBRATION);
            new SourcelinkDiagram(paint, time, height).draw(page);
            g.flush();
        } finally { p.popPose(); }
    }

    private static final class Stage {
        final Level source;
        final PonderLevel scene;
        final Map<String, BlockState> states = new HashMap<>();
        final Cow[] cows = new Cow[2];
        GuiGameElement.GuiRenderBuilder spreader;

        Stage(Level level) {
            source = level;
            scene = new PonderLevel(BlockPos.ZERO, level);
        }

        BlockState material(String id, int variant) {
            String key = variant == -1 ? id : id + "/" + variant;
            BlockState state = states.get(key);
            if (state != null) return state;
            state = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).defaultBlockState();
            if (state.hasProperty(BlockStateProperties.FACING) && id.equals("ars_nouveau:arcane_pedestal"))
                state = state.setValue(BlockStateProperties.FACING, Direction.UP);
            if (variant >= 0) {
                var prop = state.getBlock().getStateDefinition().getProperty(id.equals("minecraft:wheat") ? "age" : "fill");
                if (prop instanceof IntegerProperty n && n.getPossibleValues().contains(variant))
                    state = state.setValue(n, variant);
            }
            states.put(key,state);
            return state;
        }
    }

    private static final class Canvas implements SourcelinkDiagram.Paint {
        private static final ResourceLocation WISP = ResourceLocation.fromNamespaceAndPath("botania", "textures/particle/wisp.png");
        private final boolean celebration;
        private final GuiGraphics g;
        private final Stage stage;
        private final IRecipeSlotsView slots;
        private int center, ground;
        private float unit;
        Canvas(GuiGraphics g, Stage stage, IRecipeSlotsView slots, boolean celebration) {
            this.celebration = celebration;
            this.g = g;
            this.stage = stage;
            this.slots = slots;
        }
        @Override public void stage(int center,int ground,float unit) {
            this.center = center;
            this.ground = ground;
            this.unit = unit;
        }

        @Override public void block(int x,int y,int z,String id,int state) {
            var location = new BlockPos(x, 4+y, z);
            var value = stage.material(id,state);
            var scene = stage.scene;
            if (scene.getBlockState(location) != value) scene.setBlock(location,value,Block.UPDATE_CLIENTS);
            var current = scene.getBlockState(location);
            if (current.isAir()) return;
            var p = g.pose();
            p.pushPose();
            try {
                p.translate(center,ground,110);
                p.mulPose(Axis.XP.rotationDegrees(celebration ? CelebrationScene.PITCH : -15.5F));
                p.mulPose(Axis.YP.rotationDegrees(celebration ? CelebrationScene.YAW : -21F));
                GuiGameElement.GuiRenderBuilder model;
                if (celebration && id.equals(CelebrationScene.SPREADER)) {
                    if (stage.spreader == null) {
                        stage.spreader = CelebrationSpreader.create(scene.getBlockEntity(location));
                    }
                    model = stage.spreader;
                    if (model == null) return;
                } else {
                    model = GuiGameElement.of(current);
                }
                model.atLocal(x-.5,-y,z-.5).scale(unit).lighting(AnimatedKinetics.DEFAULT_LIGHTING).render(g);
            } finally { p.popPose(); }
        }

        @Override public void cow(int x,int feet,int scale,boolean baby) {
            int i = baby ? 1 : 0;
            if (stage.cows[i] == null) {
                Cow cow = EntityType.COW.create(stage.scene);
                if (cow == null) return;
                cow.setBaby(baby);
                stage.cows[i] = cow;
            }
            var turn = new Quaternionf().rotateZ((float)Math.PI).rotateX(.18F).rotateY(x < center ? -.83F : .83F);
            InventoryScreen.renderEntityInInventory(g, x, feet, scale, new Vector3f(), turn, null, stage.cows[i]);
        }

        @Override public void sample(int x,int y,int size) {
            var stack = slots.findSlotByName("sample").flatMap(IRecipeSlotView::getDisplayedItemStack).orElse(ItemStack.EMPTY);
            if (stack.isEmpty()) return;
            var p = g.pose();
            p.pushPose();
            try {
                p.translate(x,y,100);
                p.scale(size/16F,size/16F,1);
                g.renderItem(stack,-8,-8);
            } finally { p.popPose(); }
        }

        @Override public void effect(int index,int x,int y) {
            var effect = switch(index) {
                case 0 -> MobEffects.MOVEMENT_SPEED;
                case 1 -> MobEffects.REGENERATION;
                default -> MobEffects.DAMAGE_BOOST;
            };
            g.blit(x-5,y-5,0,10,10,Minecraft.getInstance().getMobEffectTextures().get(effect));
        }

        @Override public void wisp(float x, float y, float diameter, int rgb) {
            // Tint Botania's own particle texture per vertex, leaving the global GUI colour untouched.
            var v = g.bufferSource().getBuffer(RenderType.text(WISP));
            var m = g.pose().last().pose();
            float r = diameter * .5F;
            int color = 0xff000000 | rgb;
            v.addVertex(m,x-r,y-r,220).setColor(color).setUv(0,0).setLight(LightTexture.FULL_BRIGHT);
            v.addVertex(m,x-r,y+r,220).setColor(color).setUv(0,1).setLight(LightTexture.FULL_BRIGHT);
            v.addVertex(m,x+r,y+r,220).setColor(color).setUv(1,1).setLight(LightTexture.FULL_BRIGHT);
            v.addVertex(m,x+r,y-r,220).setColor(color).setUv(1,0).setLight(LightTexture.FULL_BRIGHT);
        }

        @Override public void box(int x,int y,int w,int h,int rgb) {
            VertexConsumer v = g.bufferSource().getBuffer(RenderType.gui());
            Matrix4f m = g.pose().last().pose();
            int color = rgb | 0xff000000;
            int depth = stage == null || unit > 0 ? 230 : 10;
            v.addVertex(m,x,y,depth).setColor(color);
            v.addVertex(m,x,y+h,depth).setColor(color);
            v.addVertex(m,x+w,y+h,depth).setColor(color);
            v.addVertex(m,x+w,y,depth).setColor(color);
        }
    }
}
