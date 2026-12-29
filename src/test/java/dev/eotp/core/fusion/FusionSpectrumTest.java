package dev.eotp.core.fusion;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static dev.eotp.core.fusion.FusionStyle.Mode.*;

/** Exercises the same emitter and local axes used in FusionRender, without a graphics context. */
final class FusionSpectrumTest {
    private static final class Trace implements FusionCurtain.Vertex {
        int vertices;
        long fingerprint;
        double visible;
        public void put(double u, double h, double v, int rgb, double alpha) {
            if (!Double.isFinite(u+h+v+alpha) || alpha < -1e-5 || Math.abs(u)>2 || Math.abs(h)>2.2 || Math.abs(v)>2.2)
                fail("Invalid stream vertex");
            vertices++;
            visible += Math.max(0,Math.min(1,alpha));
            fingerprint = 31*fingerprint + Double.doubleToLongBits(u+h*17+v*23+alpha) + rgb;
        }
    }
    @Test void activeRibbonsAtEveryDetailAndDistanceAndNoEmissionAtRest() {
        for (var mode : new FusionStyle.Mode[]{SPECTRAL,PRISM,COLOUR_TRIPLET}) {
            var style = new FusionStyle(mode,0x42ED7B,0xE1FF63,0x7EFEE0,0x06A684);
            for (int steps : new int[]{12,20,36}) for (double length : new double[]{1.79,4.79,11.79}) {
                var sink = new Trace();
                FusionSpectrum.draw(sink,style,2,.9,0,-.15,1,steps,length);
                FusionSpectrum.draw(sink,style,2,.9,1,-.15,0,steps,length);
                assertEquals(0,sink.vertices);
                for (int k=0;k<16;k++) {
                    var frame = new Trace();
                    FusionSpectrum.draw(frame,style,k%4,k*.227,1,-.15,1,steps,length);
                    assertEquals(0,frame.vertices%4);
                    assertTrue(frame.visible>5);
                }
            }
        }
    }
    @Test void originalAuroraAndQueenStreamsAreUnchanged() {
        for (var mode : new FusionStyle.Mode[]{AURORA,PEARL}) {
            var style = new FusionStyle(mode,0x448855,0xf1f198,0xccccff,0x997722);
            var baseline = new Trace();
            var after = new Trace();
            FusionCurtain.draw(baseline,style,1,2.4,.87,-.15,1,36);
            FusionSpectrum.draw(after,style,1,2.4,.87,-.15,1,36,4.79);
            assertTrue(baseline.vertices>0);
            assertEquals(baseline.vertices,after.vertices);
            assertEquals(baseline.fingerprint,after.fingerprint);
        }
    }
}
