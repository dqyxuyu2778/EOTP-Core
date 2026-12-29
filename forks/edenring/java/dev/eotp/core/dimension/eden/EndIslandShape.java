package dev.eotp.core.dimension.eden;
import net.minecraft.core.BlockPos;
import net.minecraft.util.*;
public final class EndIslandShape {
    public record IslandGeometry(float radius, float scaleX, float scale, float scaleZ,
                                  float noiseIntensity, int noiseSeed) {}

    public static IslandGeometry drawGeometry(RandomSource random, boolean flowerIslets) {
        final float radius = flowerIslets
                ? random.nextIntBetweenInclusive(6, 12)
                : random.nextIntBetweenInclusive(12, 17);
        // Unit island half-width is 0.5, so the base per-axis scale = radius / 0.5 = 2 * radius.
        final float scale = radius / 0.5F;

        // Ellipse: squash one horizontal axis relative to the other, with a random 90-degree
        // orientation swap so islands read as varied ovals instead of identical round discs. The
        // vertical scale stays at the un-squashed base so the island keeps a natural lens height.
        // waterfall_ponds stays closer to round (0.8..0.95) so the plateau is wide on BOTH axes and the
        // pond does not get pinched by a strongly squashed minor axis; flower_islets can squash harder.
        final float aspect = flowerIslets
                ? Mth.randomBetween(random, 0.55F, 0.9F)
                : Mth.randomBetween(random, 0.8F, 0.95F);
        final float major = scale;
        final float minor = scale * aspect;
        final boolean swap = random.nextBoolean();
        final float scaleX = swap ? minor : major;
        final float scaleZ = swap ? major : minor;

        // Vertical noise amplitude in world blocks is ~ intensity * scale. flower_islets gets a wavier
        // top (no pond needs a flat plateau there); waterfall_ponds stays gentle so the central plateau
        // remains inside the pond flatness gate. (SDFRadialNoiseMap peaks at the centre and fades to the
        // rim, so we keep the waterfall value modest to protect the pond probe.)
        final float noiseIntensity = (flowerIslets ? 1.6F : 0.8F) / scale;

        final int noiseSeed = random.nextInt();
        return new IslandGeometry(radius, scaleX, scale, scaleZ, noiseIntensity, noiseSeed);
    }

    public static java.util.function.Predicate<BlockPos> shape(IslandGeometry geom) {
        // Authentic End-island cone stack (mirrors IslandLayer): a wide lower lens plus a shallow
        // top cap, all END_STONE.
        SDF cone1 = makeCone(0, 0.4F, 0.2F, -0.3F);
        SDF cone2 = makeCone(0.4F, 0.5F, 0.1F, -0.1F);
        SDF cone3 = makeCone(0.5F, 0.45F, 0.03F, 0.0F);
        SDF cone4 = makeCone(0.45F, 0, 0.02F, 0.03F);

        SDF coneBottom = new SDFSmoothUnion().setRadius(0.02F).setSourceA(cone1).setSourceB(cone2);
        SDF coneTop = new SDFSmoothUnion().setRadius(0.02F).setSourceA(cone3).setSourceB(cone4);
        SDF noise = new SDFRadialNoiseMap().setSeed(geom.noiseSeed())
                                           .setRadius(0.5F)
                                           .setIntensity(geom.noiseIntensity())
                                           .setSource(coneTop);
        SDF island = new SDFSmoothUnion().setRadius(0.01F).setSourceA(noise).setSourceB(coneBottom);
        // SDFScale3D preserves the sign of the distance field per-axis (fillRecursive only tests the
        // sign), giving a true ellipse rather than a uniformly scaled disc.
        SDF scaled = new SDFScale3D().setScale(geom.scaleX(), geom.scale(), geom.scaleZ()).setSource(island);

        // Outline randomisation: warp the horizontal sample coordinates with two independent noise
        // channels BEFORE the (scaled) cone field is evaluated - the same trick TerrainGenerator uses
        // for the native islands. This bends the silhouette into lobes and bays instead of a clean
        // ellipse; y is untouched so the plateau stays flat for the pond gate. Seeds derive from the
        // island's geometry seed (no extra random draws - the documented draw order is unchanged).
        final OpenSimplexNoise warpX = new OpenSimplexNoise(geom.noiseSeed() ^ 0x51AB_11E5L);
        final OpenSimplexNoise warpZ = new OpenSimplexNoise(geom.noiseSeed() ^ 0x0FF5_E7C0L);
        final float warpAmp = geom.radius() * 0.35F;
        // fillRecursive queries getDistance in LOCAL island coords (~[-radius, +radius]). The old
        // frequency 0.09 spanned <1 noise feature across the island, so it merely TRANSLATED the
        // ellipse (why it still looked like an ellipse). 0.22 spans ~4-5 features across a 20-block
        // island => several genuine lobes and bays. Amplitude 0.35*radius makes them pronounced
        // without pinching the island apart.
        SDF warped = new SDFCoordModify().setFunction((p) -> {
            final float wx = (float) warpX.eval(p.x() * 0.22, p.z() * 0.22) * warpAmp;
            final float wz = (float) warpZ.eval(p.x() * 0.22, p.z() * 0.22) * warpAmp;
            p.set(p.x() + wx, p.y(), p.z() + wz);
        }).setSource(scaled);

        return pos -> warped.getDistance(pos.getX(), pos.getY(), pos.getZ()) < 0;
    }
    private static SDF makeCone(float radiusBottom, float radiusTop, float height, float minY) {
        float hh = height * 0.5F;
        SDF sdf = new SDFCappedCone().setHeight(hh).setRadius1(radiusBottom).setRadius2(radiusTop);
        return new SDFTranslate().setTranslate(0, minY + hh, 0).setSource(sdf);
    }

}
