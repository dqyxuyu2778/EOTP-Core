package dev.eotp.core.engraving;

import java.util.ArrayList;
import java.util.List;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.element.PonderOverlayElement;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.PonderElementBase;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Shared story for the twelve engravers. No menu packets, items or level writes outside the scene. */
public final class EngravingPonder {
    private static final String ID = "circuit_engraving";
    private EngravingPonder() {}

    public static void register(PonderSceneRegistrationHelper<ResourceLocation> scenes) {
        for (var chisel : Circuits.ENGRAVERS)
            scenes.addStoryBoard(chisel.getId(), ID, (s, u) -> teach(s, u, chisel.toStack()));
    }

    private static void teach(SceneBuilder scene, SceneBuildingUtil util, ItemStack tool) {
        var design = Circuits.TYPES.get("citrinium");
        var board = new ItemStack(Circuits.item(design.board()));
        var silicon = new ItemStack(Circuits.item(design.silicon()));
        var processor = new ItemStack(Circuits.item(design.result()));
        var pos = new BlockPos(2, 1, 2);
        var spot = new Vec3(2.5, 1.13, 2.5);
        var selection = util.select().position(pos);
        var placed = Circuits.PLACED.get(design.key()).get().defaultBlockState();
        scene.title(ID, "Engraving a printed circuit");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(1.12f);
        scene.showBasePlate();
        scene.overlay().showControls(spot, Pointing.DOWN, 25).rightClick().withItem(board);
        scene.overlay().showText(46).text("Place a printed circuit on a solid surface.").pointAt(spot);
        scene.idle(26);
        scene.world().setBlock(pos, placed, false);
        scene.world().showSection(selection, null);
        scene.idle(24);
        scene.addKeyframe();
        scene.overlay().showControls(spot, Pointing.DOWN, 36).rightClick().withItem(tool);
        scene.overlay().showText(39).text("Right-click with an engraver. Trace the pattern on the right.").pointAt(spot);
        scene.idle(42);
        var path = new Strokes(design);
        int hold = Math.max(121, path.duration + 16);
        scene.addInstruction(s -> s.addElement(new BoardOverlay(s.getCurrentTime(), hold, path, board, silicon, processor)));
        scene.idle(hold);
        scene.world().modifyBlockEntityNBT(selection, CircuitBoardEntity.class, tag -> {
            tag.putIntArray("Cuts", design.edges().stream().mapToInt(Integer::intValue).toArray());
            tag.putBoolean("Engraved", true);
        });
        scene.idle(10);
        scene.addKeyframe();
        scene.overlay().showText(43).text("Keep the engraved circuit in place. Right-click with printed silicon.").pointAt(spot);
        scene.idle(23);
        scene.overlay().showControls(spot, Pointing.DOWN, 29).rightClick().withItem(silicon);
        scene.idle(30);
        scene.world().setBlock(pos, Blocks.AIR.defaultBlockState(), false);
        scene.world().createItemEntity(spot, new Vec3(.01,.17,0), processor);
        scene.overlay().showText(53).text("Pick up the finished processor.").pointAt(spot);
        scene.idle(60);
        scene.markAsFinished();
    }

    // Motion is directed, whereas the real 5×5 cuts are undirected. Lift before starting a new stroke.
    private static final class Strokes {
        final CircuitPattern design;
        final List<Integer> cuts = new ArrayList<>();
        final int[] starts;
        int duration = 8;
        Strokes(CircuitPattern design) {
            this.design = design;
            starts = new int[design.motion().size()];
            int prev = -1;
            for (int step : design.motion()) {
                int a = step / 25, b = step % 25;
                if (prev != -1 && prev != a) duration += 4;
                starts[cuts.size()] = duration;
                cuts.add(CircuitTrace.edge(a, b));
                duration += 5;
                prev = b;
            }
        }
    }

    private static final class BoardOverlay extends PonderElementBase implements PonderOverlayElement {
        private final int start, hold;
        private final Strokes path;
        private final ItemStack board, silicon, result;

        BoardOverlay(int start, int hold, Strokes path, ItemStack board, ItemStack silicon, ItemStack result) {
            this.start = start;
            this.hold = hold;
            this.path = path;
            this.board = board;
            this.silicon = silicon;
            this.result = result;
            setVisible(true);
        }

        @Override public void render(PonderScene scene, PonderUI screen, GuiGraphics g, float partial) {
            float t = scene.getCurrentTime() - start + partial;
            if (t < 0 || t >= hold) return;
            int n = 0;
            while (n < path.starts.length && t >= path.starts[n] + 5) n++;
            var design = path.design;
            int step = n == path.starts.length ? -1 : design.motion().get(n);
            int from = step < 0 ? -1 : step / 25;
            int to = step < 0 ? -1 : step % 25;
            float scale = Math.min(1.5f, Math.min((screen.width - 24) / 176f, (screen.height - 72) / 144f));
            // Ponder draws the plate around z=200 (+/- 124 at this scene scale).
            // Scene overlays start at 100. Stay above the full rotated plate and below the UI chrome.
            g.flush();
            var pose = g.pose();
            pose.pushPose();
            try {
                pose.translate(Math.round(screen.width / 2f - 88*scale), Math.round(screen.height / 2f - 72*scale), 280);
                pose.scale(scale, scale, 1);
                EngravingArt.shell(g, 176, 144);
                g.renderItem(board, 6, 3);
                EngravingScreen.fitted(g, board.getHoverName(), 25, 7, 120, EngravingArt.INK);
                EngravingArt.close(g, 157, 5, false);
                EngravingArt.drawing(g, false, 19, path.cuts.subList(0, n), 0xff000000 | design.color(), from, -1);
                EngravingScreen.drawBoard(g, design, board, silicon, result, n);
                if (step >= 0) {
                    float f = Math.clamp((t-path.starts[n])/5f, 0f, 1f);
                    int x = Math.round(20 + 19 * (from%5 + (to%5 - from%5)*f));
                    int y = Math.round(36 + 19 * (from/5 + (to/5 - from/5)*f));
                    g.fill(x-1,y-1,x+2,y+9,0xff181924);
                    for (int i=0; i<=6; i++) g.fill(x,y+i,x+i+1,y+i+1,-1);
                }
                g.flush();
            } finally { pose.popPose(); }
        }
    }
}
