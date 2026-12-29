package dev.eotp.core.dimension.eden.client.environment.renderers;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import org.joml.Matrix4fStack;
import dev.eotp.core.dimension.eden.client.environment.TransformHelper;
import dev.eotp.core.dimension.eden.client.environment.animation.SpriteGrid;
import dev.eotp.core.dimension.eden.client.environment.weather.LightningAnimation;

public class EdenWeatherRenderer {
	private static final ResourceLocation LIGHTNING = dev.eotp.core.dimension.eden.EdenDevices.texture("textures/environment/lightning.png");
	private SpriteGrid grid = new SpriteGrid(LightningAnimation::new, (biome, random) -> {
		// Check for null biome before accessing biomeKey
		return biome != null && biome.location().equals(dev.eotp.core.dimension.eden.EdenDevices.id("brainstorm")) ? random.nextInt(3) : 0;
	});

	@SuppressWarnings("resource")
	public void render(dev.eotp.core.dimension.eden.neoforge.EdenRenderContext context) {
		PoseStack poseStack = context.matrixStack();
		ClientLevel level = context.world();
		Camera camera = context.camera();

		if (poseStack == null || camera == null || level == null) return;

		// Init

		RenderSystem.enableBlend();
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(true);
		RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.setShaderTexture(0, LIGHTNING);
		context.lightmapTextureManager().turnOnLightLayer();

		// Start

		Minecraft minecraft = context.gameRenderer().getMinecraft();
		Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
		modelViewStack.pushMatrix();
		modelViewStack.rotateY((float) Math.PI);
		RenderSystem.applyModelViewMatrix();
		try {
			poseStack.pushPose();
			if (minecraft.options.bobView().get() && (net.neoforged.fml.ModList.get().isLoaded("iris") || net.neoforged.fml.ModList.get().isLoaded("oculus"))) {
				TransformHelper.fixBobbing(poseStack, minecraft.player, context.partialTick());
			}

			ChunkPos pos = camera.getEntity().chunkPosition();
			int distance = context.gameRenderer().getMinecraft().options.renderDistance().get();
			grid.render(level, pos, distance << 1 | 1, poseStack, camera, context.partialTick(), null);
		}
		finally {
			poseStack.popPose();
			modelViewStack.popMatrix();
			RenderSystem.applyModelViewMatrix();
		}

		// Finalise

		RenderSystem.enableCull();
		RenderSystem.disableBlend();
		context.lightmapTextureManager().turnOffLightLayer();
	}
}
