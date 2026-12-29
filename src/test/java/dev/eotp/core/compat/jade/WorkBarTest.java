package dev.eotp.core.compat.jade;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.joml.Matrix4f;
import org.junit.jupiter.api.*;
import snownee.jade.api.ui.*;
import snownee.jade.impl.ui.ElementHelper;
import static org.junit.jupiter.api.Assertions.*;

class WorkBarTest {
    @BeforeAll static void boot() throws Exception {
        if (net.neoforged.fml.loading.LoadingModList.get()==null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        Class.forName("snownee.jade.util.JadeCodecs");
    }
    @Test void integerSecondsDoNotRoundEarlyOrAlterProgress() {
        for (var state : WorkReading.State.values()) {
            for (int total : new int[]{1, 19, 20, 21, 100, 110, 350, 441, Integer.MAX_VALUE}) {
                int duration = (int)((total + 19L) / 20);
                for (int i : new int[]{0, 1, 19, 20, 21, total - 1, total}) {
                    if (i > total) continue;
                    var row = new WorkReading(i, total, state);
                    var label = (TranslatableContents) row.label().getContents();
                    int elapsed = i == total ? duration : i / 20;
                    assertArrayEquals(new Object[]{elapsed + " s / " + duration + " s", (100L * i / total) + "%"}, label.getArgs());
                    assertEquals(i == total, elapsed == duration);
                    assertEquals((float)i / total, row.fraction());
                }
            }
        }
    }
    @Test void captionAndNativeSizing() throws Exception {
        for (var state : WorkReading.State.values()) {
            var data=new WorkReading(37,100,state);
            var label=(TranslatableContents)data.label().getContents();
            assertArrayEquals(new Object[]{"1 s / 5 s","37%"},label.getArgs());
            assertEquals(data,WorkReading.read(data.save()));
            var element=WorkBar.make(data,ElementHelper.INSTANCE,BoxStyle.getTransparent(),WorkTexture.tinted(0x5599dd));
            var style=element.getClass().getDeclaredField("style");
            style.setAccessible(true);
            assertTrue(((ProgressStyle)style.get(element)).fitContentX());
        }
    }
    @Test void handlesLongProductionAndMalformedSamples() {
        assertNull(WorkReading.read(new CompoundTag()));
        assertEquals(99,new WorkReading(Integer.MAX_VALUE-1,Integer.MAX_VALUE,WorkReading.State.RUNNING).percent());
        assertThrows(IllegalArgumentException.class,()->new WorkReading(-1,200,WorkReading.State.RUNNING));
        assertThrows(IllegalArgumentException.class,()->new WorkReading(1,0,WorkReading.State.RUNNING));
        var tag = new WorkReading(9,12,WorkReading.State.RUNNING).save();
        tag.putString("state","invalid");
        assertNull(WorkReading.read(tag));
    }
    @Test void sourceAndProgressClipsFollowJadeTranslationAndScale() {
        for (float scale : new float[]{0.6F,0.75F,1F,1.25F,1.5F,2F,3F,4F}) {
            var pose=new Matrix4f().translate(153.25F,31.5F,80).scale(scale,scale,1);
            for(int w=1;w<256;w++){
                var box=WorkTexture.bounds(pose,24,20,w,12);
                assertEquals((int)Math.floor(153.25F+24*scale),box.left());
                assertEquals((int)Math.ceil(153.25F+(24+w)*scale),box.right());
                assertEquals((int)Math.floor(31.5F+20*scale),box.top());
                assertEquals((int)Math.ceil(31.5F+32*scale),box.bottom());
            }
        }
    }
}
