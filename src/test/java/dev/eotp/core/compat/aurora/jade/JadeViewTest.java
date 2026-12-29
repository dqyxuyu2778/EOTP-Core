package dev.eotp.core.compat.aurora.jade;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.common.capability.SourceStorage;
import dev.eotp.core.compat.aurora.SpecialSource;
import dev.eotp.core.compat.aurora.jade.SourceReading.Role;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.*;
import org.junit.jupiter.api.Test;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.impl.ui.ElementHelper;
import static org.junit.jupiter.api.Assertions.*;

class JadeViewTest {
    @org.junit.jupiter.api.BeforeAll static void bootstrap() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test void automaticallyFindsLateSidedProviderWithoutLookingAtAnId() throws Exception {
        var ctor = RegisterCapabilitiesEvent.class.getDeclaredConstructor();
        ctor.setAccessible(true);
        var e = ctor.newInstance();
        // Isolated test capability of the same type. No addition to the game's source graph.
        var capability = BlockCapability.createSided(ResourceLocation.parse("eotp_test:example_source"), ISourceCap.class);
        var discovered = SourceTargets.discover(e,capability);
        var tank = new SourceStorage(7450,2000,2000,1279);
        e.registerBlock(capability,(lvl,pos,state,be,face) -> face == Direction.EAST ? tank : null,Blocks.CALCITE);
        assertTrue(discovered.get().contains(Blocks.CALCITE));
        assertFalse(discovered.get().contains(Blocks.STONE));
        assertSame(discovered.get(), discovered.get());
        var rows = SourceProbe.read(null,face -> capability.getCapability(null,BlockPos.ZERO,
                Blocks.CALCITE.defaultBlockState(),null,face));
        assertEquals(List.of(new SourceReading(null,1279,7450,Role.STORAGE)),rows);
    }

    @Test void fullPrecisionGroupingNoInfinityOrShorthand() {
        for (int amount : new int[]{0,1,999,1000,10000,1000000,10240000,Integer.MAX_VALUE})
            assertEquals(String.format(Locale.ROOT,"%,d",amount),SourceBars.number(amount));
        assertEquals("1,000,000",SourceBars.number(1000000));
    }

    @Test void usesTheJadeFluidProgressClassAndAnAnimatedOverlay() throws Exception {
        // Same bootstrap order as Jade, whose theme codecs refer back to BoxStyle.
        Class.forName("snownee.jade.util.JadeCodecs");
        var helper = ElementHelper.INSTANCE;
        var box = BoxStyle.getTransparent();
        var reference = helper.progress(.6F,Component.literal("Water"),helper.progressStyle(),box,true);
        for (int i=0; i<=SpecialSource.maxJarState(); i++) {
            var kind = SpecialSource.byState(i);
            var row = new SourceReading(kind,6000,10000,Role.STORAGE);
            var element = SourceBars.make(row,helper,box);
            assertEquals(reference.getClass(),element.getClass());
            var progress = element.getClass().getDeclaredField("progress");
            progress.setAccessible(true);
            assertEquals(.6F,progress.getFloat(element));
            var style = element.getClass().getDeclaredField("style");
            style.setAccessible(true);
            var overlay = snownee.jade.api.ui.ProgressStyle.class.getDeclaredField("overlay");
            overlay.setAccessible(true);
            assertInstanceOf(SourceBars.Fill.class,overlay.get(style.get(element)));
            var msg = element.getClass().getDeclaredField("text");
            msg.setAccessible(true);
            assertEquals(SourceBars.caption(row),msg.get(element));
        }
    }

    @Test void allStorageRolesUseJustTheSourceNameAndNumbers() {
        for (int i=0; i<=SpecialSource.maxJarState(); i++) {
            var kind = SpecialSource.byState(i);
            var name = Component.translatable(kind == null ? "jade.eotp_core.source.ordinary" : kind.translationKey());
            for (var role : List.of(Role.STORAGE,Role.INPUT,Role.OUTPUT)) {
                var row = new SourceReading(kind,2000,10000,role);
                assertEquals(Component.translatable("jade.eotp_core.source.amount",name,"2,000","10,000"),
                        SourceBars.caption(SourceReading.load(row.save())));
                var stock = new SourceReading(kind,35000,0,role);
                assertEquals(Component.translatable("jade.eotp_core.source.stock",name,"35,000"),
                        SourceBars.caption(SourceReading.load(stock.save())));
            }
        }
        assertEquals(SourceBars.caption(new SourceReading(null,0,10000,Role.STORAGE)),
                SourceBars.caption(new SourceReading(null,0,10000,Role.EMPTY_BANK)));
    }

    @Test void identicalSourceInSeparatePortsGetsTwoIndependentAmountsWithoutRoleLabels() throws Exception {
        Class.forName("snownee.jade.util.JadeCodecs");
        var label = Component.translatable(SpecialSource.CELEBRATION.translationKey());
        for (var role : List.of(Role.INPUT,Role.OUTPUT)) {
            var row = new SourceReading(SpecialSource.CELEBRATION,role == Role.INPUT ? 4000 : 2000,10000,role);
            var bar = SourceBars.make(row,ElementHelper.INSTANCE,BoxStyle.getTransparent());
            var text = bar.getClass().getDeclaredField("text");
            text.setAccessible(true);
            assertEquals(Component.translatable("jade.eotp_core.source.amount",label,
                    role == Role.INPUT ? "4,000" : "2,000","10,000"),text.get(bar));
        }
    }
}
