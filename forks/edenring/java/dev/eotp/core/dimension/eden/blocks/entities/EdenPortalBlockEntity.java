package dev.eotp.core.dimension.eden.blocks.entities;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import dev.eotp.core.dimension.eden.EdenDevices;
import dev.eotp.core.dimension.eden.world.EdenPortal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;


public class EdenPortalBlockEntity extends BlockEntity {
	private int checkTicks;
	private long ticks;
	private AABB box;
	
	public EdenPortalBlockEntity(BlockPos blockPos, BlockState blockState) {
		super(EdenDevices.PORTAL_ENTITY.get(), blockPos, blockState);
	}
	
	@OnlyIn(Dist.CLIENT)
	public static <T extends BlockEntity> void clientTick(Level level, BlockPos blockPos, BlockState state, T entity) {
		if (entity == null || !(entity instanceof EdenPortalBlockEntity)) {
			return;
		}
		((EdenPortalBlockEntity) entity).ticks++;
	}
	
	@OnlyIn(Dist.CLIENT)
	public long getTicks() {
		return ticks;
	}
	
	public static <T extends BlockEntity> void serverTick(Level level, BlockPos blockPos, BlockState state, T entity) {
		if (entity == null || !(entity instanceof EdenPortalBlockEntity)) {
			return;
		}
		
		EdenPortalBlockEntity portal = (EdenPortalBlockEntity) entity;
		
		if (portal.checkTicks > 10) {
			portal.checkTicks = 0;
			if (!EdenPortal.checkOldPortal(level, blockPos)) {
				EdenPortal.destroyPortal(level, blockPos);
				level.setBlockAndUpdate(blockPos, Blocks.AIR.defaultBlockState());
				portal.setRemoved();
				return;
			}
		}
		portal.checkTicks++;
		
		if (portal.box == null) {
			portal.box = new AABB(blockPos);
			portal.box = portal.box.inflate(0.5, 0, 0.5).setMaxY(blockPos.getY() + 3);
		}
		
		List<Entity> entities = level.getEntities((Entity)null, portal.box, traveler -> {
            if (!traveler.isAlive() || traveler.isPassenger()) return false;
            if (traveler.isOnPortalCooldown()) {
                traveler.setPortalCooldown(20);
                return false;
            }
            return true;
        });
		
		if (entities.isEmpty()) {
			return;
		}

		MinecraftServer server = level.getServer();
		ResourceKey<Level> key;
		if (level.dimension().equals(EdenDevices.LEVEL)) {
			key = Level.OVERWORLD;
		} else key = EdenDevices.LEVEL;
		ServerLevel destination = server.getLevel(key);
		
		if (destination == null) {
			return;
		}
		
		MutableBlockPos preExit = getExit(destination, blockPos);
		if (preExit == null) {
			preExit = blockPos.mutable();
			getLand(destination, preExit);
			if (preExit.getY() == 130 && destination.getBlockState(preExit.below(2)).isAir()) {
				dev.eotp.core.dimension.eden.world.LandingIsland.place(destination, preExit.below(2));
			}
			EdenPortal.buildPortal(destination, preExit);
		}
		
		final MutableBlockPos exit = preExit;
		for (Entity traveler : entities) {
			var arrived = traveler.changeDimension(new DimensionTransition(destination,
					Vec3.atBottomCenterOf(exit), Vec3.ZERO, traveler.getYRot(), traveler.getXRot(),
					DimensionTransition.PLACE_PORTAL_TICKET));
			if (arrived != null) arrived.setPortalCooldown(20);
		}
	}

	private static MutableBlockPos getExit(Level level, BlockPos start) {
		int x1 = (start.getX() >> 4) - 1;
		int z1 = (start.getZ() >> 4) - 1;
		int x2 = x1 + 3;
		int z2 = z1 + 3;
		List<BlockEntity> entityList = new ArrayList<BlockEntity>();
		for (int x = x1; x < x2; x++) {
			for (int z = z1; z < z2; z++) {
				Map<BlockPos, BlockEntity> entities = level.getChunk(x, z).getBlockEntities();
				entityList.addAll(entities.values().stream().filter(entity -> entity instanceof EdenPortalBlockEntity).toList());
			}
		}
		final int size = entityList.size();
		if (size == 0) {
			return null;
		}
		BlockEntity target = size == 1 ? entityList.get(0) : entityList.get(level.random.nextInt(size));
		return target.getBlockPos().mutable();
	}
	
	private static void getLand(Level level, MutableBlockPos pos) {
		int top = level.getHeight(Types.WORLD_SURFACE, pos.getX(), pos.getZ());
		pos.setY(top);
		while (pos.getY() > level.getMinBuildHeight() && level.getBlockState(pos).canBeReplaced()) {
			pos.move(0, -1, 0);
		}
		if (pos.getY() <= level.getMinBuildHeight()) pos.setY(128);
		pos.move(0, 2, 0);
	}
}
