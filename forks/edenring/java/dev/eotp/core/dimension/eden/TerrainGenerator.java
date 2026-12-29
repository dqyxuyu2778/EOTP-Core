package dev.eotp.core.dimension.eden;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.Random;

public class TerrainGenerator {
	
	private final IslandLayer largeIslands;
	private final IslandLayer mediumIslands;
	private final IslandLayer smallIslands;
	
	public TerrainGenerator(long seed) {
		Random random = new Random(seed);
		largeIslands = new IslandLayer(random.nextInt(), new LayerOptions(300, 200, 20));
		mediumIslands = new IslandLayer(random.nextInt(), new LayerOptions(150, 100, 40));
		smallIslands = new IslandLayer(random.nextInt(), new LayerOptions(60, 50, 60));
	}
	
	public void fillTerrainDensity(double[] buffer, BlockPos pos, double scaleXZ, double scaleY, float[] floatBuffer) {
		fillTerrainDensity(floatBuffer, pos, scaleXZ, scaleY);
		for (short i = 0; i < buffer.length; i++) {
			buffer[i] = floatBuffer[i];
		}
	}

	public void fillTerrainDensity(float[] buffer, BlockPos pos, double scaleXZ, double scaleY) {
		largeIslands.clearCache();
		mediumIslands.clearCache();
		smallIslands.clearCache();
		
		int x = Mth.floor(pos.getX() / scaleXZ);
		int z = Mth.floor(pos.getZ() / scaleXZ);
		double px = x * scaleXZ;
		double pz = z * scaleXZ;
		
		largeIslands.updatePositions(px, pz);
		mediumIslands.updatePositions(px, pz);
		smallIslands.updatePositions(px, pz);
		
		for (int y = 0; y < buffer.length; y++) {
			double py = y * scaleY + pos.getY();
			float dist = largeIslands.getDensity(px, py, pz);
			if (dist < 0.3F) {
				dist = MHelper.max(dist, mediumIslands.getDensity(px, py, pz));
			}
			if (dist < 0.3F) {
				dist = MHelper.max(dist, smallIslands.getDensity(px, py, pz));
			}
			buffer[y] = dist;
		}
	}
	
	public float getTerrainDensity(int x, int y, int z) {
		largeIslands.clearCache();
		mediumIslands.clearCache();
		smallIslands.clearCache();
		
		largeIslands.updatePositions(x, z);
		mediumIslands.updatePositions(x, z);
		smallIslands.updatePositions(x, z);
		
		float dist = largeIslands.getDensity(x, y, z);
		if (dist < 0.3F) {
			dist = MHelper.max(dist, mediumIslands.getDensity(x, y, z));
		}
		if (dist < 0.3F) {
			dist = MHelper.max(dist, smallIslands.getDensity(x, y, z));
		}
		return dist;
	}

}
