package dev.eotp.core.client.skilltree;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.settings.*;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid="eotp_core",value=Dist.CLIENT)
public final class SkillTreeClient {
    private static final KeyMapping OPEN = new KeyMapping("key.eotp_core.skill_tree", KeyConflictContext.IN_GAME,
            KeyModifier.CONTROL, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_T, "key.categories.eotp_core.skill_tree");
    // Identity guards the shortcut session. Opening either book normally never opts it in.
    private static Screen hosted;
    private static TreeTab requested;

    @EventBusSubscriber(modid="eotp_core",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
    public static final class Register {
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e) { e.register(OPEN); }
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post e) {
        var mc=Minecraft.getInstance();
        while(OPEN.consumeClick()) if(mc.player!=null && mc.screen==null) {
            for(var t:TreeTab.values()) if(t.available()){open(t);break;}
        }
    }

    static void open(TreeTab tab) {
        if(!tab.available()) return;
        var mc=Minecraft.getInstance();
        requested=tab;
        try {
            switch(tab) {
                case SKILLS, KNOWLEDGE -> mc.setScreen(new TreeOverview(tab));
                case ASTRAL -> mc.setScreen(hellfirepvp.astralsorcery.client.screen.tome.TomeResearchScreen.getOpenTome());
                case THAUM -> com.leclowndu93150.thaumaturge.content.research.book.ThaumonomiconClientOpener.open();
                case TIER -> mc.setScreen(new dev.shadowsoffire.apotheosis.client.WorldTierSelectScreen());
            }
        } finally { requested=null; }
    }

    private static TreeTab nativeTab(Screen s) {
        if(s==null)return null;
        String n=s.getClass().getName();
        if(n.startsWith("hellfirepvp.astralsorcery.client.screen.tome."))return TreeTab.ASTRAL;
        if(n.equals("com.leclowndu93150.thaumaturge.client.screen.research.EntryDetailScreen") ||
                n.equals("com.leclowndu93150.thaumaturge.client.screen.research.ThaumonomiconBrowserScreen"))return TreeTab.THAUM;
        if(n.startsWith("dev.shadowsoffire.apotheosis.client.WorldTier") && n.endsWith("Screen"))return TreeTab.TIER;
        return null;
    }

    @SubscribeEvent public static void opening(ScreenEvent.Opening e) {
        var next=e.getNewScreen();
        if(next==null)return;
        String name=next.getClass().getName();
        if(name.equals("net.tslat.aoa3.client.gui.adventgui.AdventMainGui") || name.equals("net.tslat.aoa3.client.gui.adventgui.AdventGuiTabPlayer"))e.setNewScreen(new TreeOverview(TreeTab.SKILLS));
        else if(name.equals("net.jitl.client.gui.overlay.PlayerStats"))e.setNewScreen(new TreeOverview(TreeTab.KNOWLEDGE));
        TreeTab t=nativeTab(next);
        boolean shortcut=t!=null && (requested==t || t==TreeTab.TIER ||
                (hosted!=null && e.getCurrentScreen()==hosted && nativeTab(hosted)==t));
        hosted=shortcut?next:null;
    }

    @SubscribeEvent public static void closing(ScreenEvent.Closing e) { if(hosted==e.getScreen())hosted=null; }

    private static TreeTab displayed(Screen s) {
        TreeTab t=nativeTab(s);
        // Apotheosis uses NeoForge GUI layers for its tutorial and tier details.
        return s==hosted || (t==TreeTab.TIER && nativeTab(hosted)==t) ? t : null;
    }

    // Leave the actual Screen active for vanilla focus, networking, key input and native callbacks.
    // Fit its full original coordinate space below the tab strip and invert the same transform for input.
    private record View(float scale,float left) {
        static View of(Screen s) {
            float scale=Math.max(.1f,(s.height-TreeChrome.BAR-2f)/s.height);
            return new View(scale,(s.width-s.width*scale)/2);
        }
        double x(double v) {return (v-left)/scale;}
        double y(double v) {return (v-TreeChrome.BAR)/scale;}
    }
    @SubscribeEvent public static void render(ScreenEvent.Render.Pre e) {
        Screen s=e.getScreen();TreeTab t=displayed(s);
        if(t==null)return;
        var g=e.getGuiGraphics();View v=View.of(s);
        e.setCanceled(true);
        if(s==hosted) g.fill(0,0,s.width,s.height,TreeChrome.EDGE);
        g.enableScissor(0,TreeChrome.BAR,s.width,s.height);
        g.pose().pushPose();
        try {
            g.pose().translate(v.left,TreeChrome.BAR,0);
            g.pose().scale(v.scale,v.scale,1);
            s.renderWithTooltip(g,(int)Math.floor(v.x(e.getMouseX())),(int)Math.floor(v.y(e.getMouseY())),e.getPartialTick());
            g.flush();
        } finally {g.pose().popPose();g.disableScissor();}
        TreeChrome.header(g,s.width,t);
    }
    @SubscribeEvent public static void press(ScreenEvent.MouseButtonPressed.Pre e) {
        Screen s=e.getScreen();TreeTab t=displayed(s);if(t==null)return;
        e.setCanceled(true);
        if(TreeChrome.headerClick(s.width,e.getMouseX(),e.getMouseY(),e.getButton(),t))return;
        View v=View.of(s);s.mouseClicked(v.x(e.getMouseX()),v.y(e.getMouseY()),e.getButton());
    }
    @SubscribeEvent public static void release(ScreenEvent.MouseButtonReleased.Pre e) {
        Screen s=e.getScreen();if(displayed(s)==null)return;
        e.setCanceled(true);View v=View.of(s);s.mouseReleased(v.x(e.getMouseX()),v.y(e.getMouseY()),e.getButton());
    }
    @SubscribeEvent public static void drag(ScreenEvent.MouseDragged.Pre e) {
        Screen s=e.getScreen();if(displayed(s)==null)return;
        e.setCanceled(true);View v=View.of(s);
        s.mouseDragged(v.x(e.getMouseX()),v.y(e.getMouseY()),e.getMouseButton(),e.getDragX()/v.scale,e.getDragY()/v.scale);
    }
    @SubscribeEvent public static void scroll(ScreenEvent.MouseScrolled.Pre e) {
        Screen s=e.getScreen();if(displayed(s)==null)return;
        e.setCanceled(true);if(e.getMouseY()<TreeChrome.BAR)return;
        View v=View.of(s);s.mouseScrolled(v.x(e.getMouseX()),v.y(e.getMouseY()),e.getScrollDeltaX(),e.getScrollDeltaY());
    }
}
