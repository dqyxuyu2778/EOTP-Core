package dev.eotp.core.integration.voidschool;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

/** Zero-based exposures of the 60 fps double-sword performance. */
public final class RuneTwinTimeline {
    // The motion and slash resources use source frames; playback begins at the approved stance.
    public static final int FIRST_FRAME = 120;
    public static final int LAST_FRAME = 529;
    public static final int FRAMES_PER_TICK = 3;
    static final int DURATION_TICKS = Math.ceilDiv(LAST_FRAME - FIRST_FRAME + 1, FRAMES_PER_TICK);
    public static final int[] START = {18,22,44,187,209,216,246,260,270,280,290,304,316,343,368,442};
    public static final int[] END_LEFT = {24,43,78,208,220,244,260,270,278,295,309,315,338,367,397,477};
    public static final int[] END_RIGHT = {23,41,89,206,219,242,259,272,281,294,307,314,342,363,411,-1};
    public static final int[] CONTACT = {18,25,49,192,209,222,252,263,270,284,300,306,320,346,378,468};

    static final int FIRST_CONTACT_INDEX = (int) Arrays.stream(CONTACT).takeWhile(frame -> frame < FIRST_FRAME).count();

    static float sourceFrame(long elapsedTicks, float partialTick) {
        return Mth.clamp(FIRST_FRAME + (elapsedTicks + partialTick) * FRAMES_PER_TICK, FIRST_FRAME, LAST_FRAME);
    }

    // Preserve the original arsenal theme indices. The UI cycles realms in a different order.
    private static final List<String> REALMS = List.of(
            "shyrelands","runandor","lborean","lunalus","dustopia","greckon","immortallis","ancient_cavern",
            "abyss","barathos","candyland","celeve","creeponia","crystevia","deeplands","gardencia",
            "haven","iromine","lelyetia","mysterium","nowhere","precasia","vox_ponds");

    public static String realmName(int index) { return REALMS.get(index); }

    /** A weapon keeps its last rolled form between strokes; the final flash transfers to the right hand. */
    public static int strikeAt(int poseFrame, boolean left) {
        int strike = left ? START.length - 1 : START.length - 2;
        while (strike > 0 && poseFrame < START[strike]) strike--;
        return strike;
    }

    // Keep logical spell slots unchanged. Map physical hands independently across a wrist exchange.
    static int heldStrike(int frame,boolean left){
        return strikeAt(frame,frame<442||!left);
    }

    static boolean logicalLeft(int strike,boolean left){
        return left != (strike==3 || strike==5 || strike==9 || strike==13 || strike==15);
    }

    static byte[] draw(long seed) {
        RandomSource random = RandomSource.create(seed);
        byte[] draws = new byte[31];
        for (int i = 0; i < draws.length; i++) draws[i] = (byte) random.nextInt(REALMS.size());
        return draws;
    }

    /** All ordinary strokes have a leading and a companion blade. The finisher reuses the leading logical card. */
    static int drawIndex(int strike, boolean left) {
        if (strike == 15) return left ? 15 : drawIndex(14, false);
        boolean leadingLeft = (strike & 1) != 0;
        return left == leadingLeft ? strike : 16 + strike;
    }

    private static final class Motion {
        static final short[] POSITIONS = read();
        static short[] read() {
            final String file = "/data/eotp_core/rune_twin/combat.bin";
            try (InputStream raw = RuneTwinTimeline.class.getResourceAsStream(file)) {
                if (raw == null) throw new IOException("Missing " + file);
                DataInputStream in = new DataInputStream(raw);
                if (in.readInt() != 0x52545731 || in.readUnsignedShort() != LAST_FRAME + 1)
                    throw new IOException("Unexpected double-sword motion header");
                short[] data = new short[(LAST_FRAME + 1) * 2 + CONTACT.length * 3];
                for (int i = 0; i < data.length; i++) data[i] = in.readShort();
                if (in.read() != -1) throw new IOException("Unexpected trailing double-sword motion samples");
                return data;
            } catch (IOException ex) {
                throw new IllegalStateException("Cannot read double-sword motion", ex);
            }
        }
    }

    /** Pixels in the same scene space as the client's joint positions (16 pixels/block). */
    static Vec3 rootAt(int frame) {
        int i = frame * 2;
        return new Vec3(Motion.POSITIONS[i] / 64.0, Motion.POSITIONS[i + 1] / 64.0, 0);
    }

    static Vec3 contactPoint(int strike) {
        int i = (LAST_FRAME + 1) * 2 + strike * 3;
        return new Vec3(Motion.POSITIONS[i] / 64.0, Motion.POSITIONS[i + 1] / 64.0, Motion.POSITIONS[i + 2] / 64.0);
    }

    private RuneTwinTimeline() {}
}
