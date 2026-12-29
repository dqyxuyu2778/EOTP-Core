package dev.eotp.core.client;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.client.TrinityMount.Action;
import dev.eotp.core.client.TrinityMount.Playback;
import dev.eotp.core.compat.artifice.MagicBulletGun;
import dev.eotp.core.compat.artifice.TrinityEquip;
import io.redspace.irons_artifice.client.ClientHelper;
import io.redspace.irons_artifice.client.HeldItemRenderContext;
import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.item.ReloadState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.zip.GZIPInputStream;

public final class TrinityRevolverRenderer implements GeoRenderProvider {
    private record Rig(float[] camera, int bones, TrinityMesh.Part[] parts, Map<String, float[][]> poses) {}
    private record Assets(TrinityMount mount, TrinityMesh[] parts, TrinityMesh[] glass, Map<String, float[][]> poses) {}
    private static final Map<LivingEntity, Hands> HANDS = new WeakHashMap<>();

    private static final class Hands {
        final Playback main = new Playback(), off = new Playback();
        int slot = -1;
        boolean offhand;

        Playback get(InteractionHand hand) {
            return hand == InteractionHand.MAIN_HAND ? main : off;
        }

        void refresh(LivingEntity owner) {
            boolean local = owner instanceof LocalPlayer;
            int next = trinity(owner.getMainHandItem())
                    ? (owner instanceof LocalPlayer p ? p.getInventory().selected : 0) : -1;
            boolean second = trinity(owner.getOffhandItem());
            double t = local ? now(owner, 0) : Double.NEGATIVE_INFINITY;
            if (next != slot) main.equip(next == -1 ? Double.NEGATIVE_INFINITY : t);
            if (second != offhand) off.equip(second ? t : Double.NEGATIVE_INFINITY);
            slot = next;
            offhand = second;
        }
    }

    private static Hands hands(LivingEntity owner) {
        var state = HANDS.computeIfAbsent(owner, unused -> new Hands());
        state.refresh(owner);
        return state;
    }

    private static final String[] METALS = {"neptune", "valkyrie", "phoenix"};
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[8];
    private static final ResourceLocation[] VARIANTS = new ResourceLocation[3];
    static {
        for (int i = 0; i < TEXTURES.length; i++) TEXTURES[i] = texture("t" + i);
        for (int i = 0; i < METALS.length; i++) VARIANTS[i] = texture(METALS[i]);
    }
    private static volatile Assets assets;
    private BlockEntityWithoutLevelRenderer customRenderer;

    private static ResourceLocation texture(String name) {
        return EOTPCore.id("textures/item/trinity_revolver/" + name + ".png");
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, TrinityRevolverRenderer::hand);
        NeoForge.EVENT_BUS.addListener(TrinityRevolverRenderer::tick);
    }

    private static boolean trinity(ItemStack stack) {
        return stack.is(MagicBulletGun.TRINITY_REVOLVER.get());
    }

    private static double now(LivingEntity owner, float partial) {
        return owner.level().getGameTime() + partial;
    }

    public static void shot(LivingEntity owner) {
        // The existing TRINITY_SHOT packet carries the shooter, not a hand.
        // Keep Iron's main-hand priority and never play the shot on both guns.
        var hand = trinity(owner.getMainHandItem()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        var data = assets;
        if (data == null || !trinity(owner.getItemInHand(hand))) return;
        double t = now(owner, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        hands(owner).get(hand).fire(t, data.poses.get("fire"));
    }

    @EventBusSubscriber(modid=EOTPCore.MOD_ID, value=Dist.CLIENT)
    public static final class Resources {
        @SubscribeEvent public static void listeners(RegisterClientReloadListenersEvent event) {
            if (net.neoforged.fml.ModList.get().isLoaded("irons_artifice"))
                event.registerReloadListener((ResourceManagerReloadListener)TrinityRevolverRenderer::load);
        }
    }

    private static void load(ResourceManager manager) {
        try (var in = new InputStreamReader(new GZIPInputStream(
                manager.open(EOTPCore.id("trinity_revolver/rig.json.gz"))), StandardCharsets.UTF_8)) {
            Rig rig = new Gson().fromJson(in, Rig.class);
            float[][] equip = rig.poses.get("equip");
            if (rig.bones != 18 || rig.camera.length != 16 || equip.length != 70
                    || rig.poses.get("fire").length != 26 || rig.poses.get("reload").length != 154)
                throw new IOException("Bad Trinity revolver rig");
            var mount = new TrinityMount(rig.camera, equip[equip.length - 1]);
            // Exported arm cubes are retained for authoring. Use Minecraft's skin mesh,
            // native UV layout and sleeve layer in game, never a second pair of hands.
            var parts = Arrays.stream(rig.parts).filter(p -> p.tex() != 6)
                    .map(TrinityMesh::new).toArray(TrinityMesh[]::new);
            var glass = Arrays.stream(parts).filter(TrinityMesh::glass).toArray(TrinityMesh[]::new);
            if (glass.length != 4) throw new IOException("Expected four crystal blades");
            assets = new Assets(mount, Arrays.stream(parts).filter(q->!q.glass()).toArray(TrinityMesh[]::new),
                    glass, rig.poses);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static void tick(ClientTickEvent.Post event) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            if (!HANDS.isEmpty()) HANDS.clear();
            return;
        }
        if (trinity(player.getMainHandItem()) || trinity(player.getOffhandItem())) {
            var state = hands(player);
            // Reload can start and finish while a cinematic suppresses both hand events.
            if (state.slot >= 0 && GunItem.isReloading(player.getMainHandItem())) state.main.reload();
            if (state.offhand && GunItem.isReloading(player.getOffhandItem())) state.off.reload();
        } else {
            HANDS.remove(player);
        }
    }

    private static Action clip(Assets data, LivingEntity owner, InteractionHand hand, ItemStack stack, float partial) {
        int end = data.poses.get("equip").length - 1;
        if (hand == null) return new Action("equip", end, null);
        var playback = owner == null ? null : hands(owner).get(hand);
        var reload = ReloadState.get(stack);
        if (reload != null && !reload.isFinished() && reload.duration() > 0) {
            if (playback != null) playback.reload();
            return new Action("reload", reload.percent(partial) * (data.poses.get("reload").length - 1), null);
        }
        return playback == null ? new Action("equip", end, null)
                : playback.at(now(owner, partial), end, data.poses.get("fire").length);
    }

    private static void hand(RenderHandEvent event) {
        // Give native scoping and other full-screen animations precedence.
        if (event.isCanceled()) return;
        Assets data = assets;
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (data == null || player == null) return;
        var hand = event.getHand();
        var other = hand == InteractionHand.MAIN_HAND ? player.getOffhandItem() : player.getMainHandItem();
        var stack = event.getItemStack();
        if (!trinity(stack) && !trinity(other)) return;
        var exclusive = ClientHelper.getHandHoldingTwoHandedGun(player);
        if (!trinity(stack)) {
            // Respect Iron's offhand downgrade when the main hand already holds
            // another item. Never hide it unless the gun actually owns both hands.
            if (stack.isEmpty() || (exclusive != null && exclusive != hand))
                event.setCanceled(true);
            return;
        }
        event.setCanceled(true);
        if (!trinity(player.getItemInHand(hand)) || mc.getCameraEntity() != player
                || player.isScoping() || GunItem.isScoping(player)) return;
        if (exclusive != null && exclusive != hand) return;
        boolean left = (player.getMainArm() == HumanoidArm.LEFT) ^ (hand == InteractionHand.OFF_HAND);
        var action = clip(data, player, hand, stack, event.getPartialTick());
        boolean support = other.isEmpty() || exclusive == hand;
        draw(data, event.getMultiBufferSource(), event.getPoseStack().last().pose(), stack, action,
                true, left, true, player, support, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
    }

    private static void drawLayer(MultiBufferSource buffers, Matrix4f[] bones, TrinityMesh part, int metal,
                                  Action action, int light, int overlay) {
        Matrix4f m = bones[part.bone];
        if (!TrinityMesh.visible(m)) return;
        var texture = part.texture == 5 ? VARIANTS[metal] : TEXTURES[part.texture];
        var out = buffers.getBuffer(part.glass() ? RenderType.entityTranslucentCull(texture)
                : RenderType.entityCutoutNoCull(texture, false));
        float charge = TrinityMount.charge(part.texture, "reload".equals(action.key()) ? action.frame() : -1);
        int faceLight = TrinityMount.crystalLight(part.texture, light, charge);
        part.emit(m, charge, (x,y,z,u,v,shade,nx,ny,nz) -> out.addVertex(x,y,z)
                .setColor(shade, shade, shade, 255).setUv(u,v)
                .setOverlay(overlay).setLight(faceLight).setNormal(nx,ny,nz));
    }

    private static void draw(Assets data, MultiBufferSource buffers, Matrix4f parent, ItemStack stack,
                             Action action, boolean first, boolean left, boolean held, LocalPlayer player,
                             boolean support, int light, int overlay) {
        boolean slim = first && player.getSkin().model() == PlayerSkin.Model.SLIM;
        float[][] track = data.poses.get(action.key());
        var bones = data.mount.pose(parent, track, action.frame(), first, left, slim, held, action.origin());
        int metal = TrinityEquip.color(stack);
        for (var part : data.parts) drawLayer(buffers, bones, part, metal, action, light, overlay);
        boolean showArms = first && !player.isInvisible();
        boolean showHelper = showArms && support && TrinityMesh.visible(bones[TrinityMount.SUPPORT_ARM]);
        if (showArms) {
            NativeArms.render(player, buffers, light, bones[TrinityMount.FIRING_ARM], left, !left, slim);
            if (showHelper) NativeArms.render(player, buffers, light, bones[TrinityMount.SUPPORT_ARM], left, left, slim);
        }
        // Finish opaque surfaces and both hands before viewing them through the crystal.
        for (int used = 0; ; ) {
            int i = TrinityMesh.farthest(data.glass, bones, used);
            if (i < 0) break;
            used |= 1 << i;
            drawLayer(buffers, bones, data.glass[i], metal, action, light, overlay);
        }
        if (held) {
            var gun = bones[TrinityMount.FRAME];
            var initialBore = "fire".equals(action.key())
                    ? data.mount.initialBore(parent, action.origin() == null ? track[0] : action.origin(), first, left)
                    : gun;
            TrinityRevolverFx.render(buffers, gun, bones[TrinityMount.CYLINDER], action.key(), action.frame(),
                    metal, light, first, bones, initialBore, showHelper);
        }
    }

    static final class NativeArms {
        static final ModelPart WIDE = create(false), SLIM = create(true);
        private static ModelPart create(boolean slim) {
            var root = LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, slim), 64, 64).bakeRoot();
            for (String name : new String[]{"right_arm", "left_arm", "right_sleeve", "left_sleeve"})
                root.getChild(name).setPos(0, 0, 0);
            return root;
        }

        static void render(LocalPlayer player, MultiBufferSource buffers, int light,
                           Matrix4f arm, boolean mirrored, boolean right, boolean slim) {
            if (!TrinityMesh.visible(arm)) return;
            var pose = new PoseStack();
            pose.mulPose(TrinityMount.skin(arm, mirrored, right, slim));
            var model = slim ? SLIM : WIDE;
            var skin = player.getSkin().texture();
            model.getChild(right ? "right_arm" : "left_arm").render(pose,
                    buffers.getBuffer(RenderType.entitySolid(skin)), light, OverlayTexture.NO_OVERLAY);
            if (player.isModelPartShown(right ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE))
                model.getChild(right ? "right_sleeve" : "left_sleeve").render(pose,
                        buffers.getBuffer(RenderType.entityTranslucent(skin)), light, OverlayTexture.NO_OVERLAY);
        }
    }

    @Override public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
        if (customRenderer == null) {
            var mc = Minecraft.getInstance();
            customRenderer = new BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels()) {
                @Override public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose,
                                                   MultiBufferSource buffers, int light, int overlay) {
                    Assets data = assets;
                    if (data == null) return;
                    boolean left = ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
                    boolean held = left || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
                    var owner = held ? HeldItemRenderContext.holder() : null;
                    InteractionHand hand = !held ? null : owner == null || (owner.getMainArm() == HumanoidArm.LEFT) == left
                            ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                    var action = clip(data, owner, hand, stack, mc.getTimer().getGameTimeDeltaPartialTick(false));
                    // The item JSON explicitly clears gun_display's held transforms.
                    // ItemRenderer still pre-translates by -0.5 on all three axes.
                    var parent = new Matrix4f(pose.last().pose()).translate(.5f, .5f, .5f);
                    draw(data, buffers, parent, stack, action, false, left, held, null, false, light, overlay);
                }
            };
        }
        return customRenderer;
    }
}
