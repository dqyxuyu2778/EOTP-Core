package dev.eotp.core.optical;

import appeng.api.ids.AEComponents;
import appeng.api.networking.IGridNodeListener;
import appeng.api.parts.*;
import appeng.items.parts.PartModels;
import appeng.me.service.P2PService;
import appeng.parts.p2p.*;
import appeng.util.SettingsFrom;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.EOTPCore;
import java.util.*;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamProperties;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.*;

public final class BeamTunnel extends P2PTunnelPart<BeamTunnel> {
    private static final P2PModels MODELS = new P2PModels(EOTPCore.id("part/p2p/optical_p2p_tunnel"));
    private RelaySource source;
    private List<BeamView> visual = List.of();

    public BeamTunnel(IPartItem<?> item) { super(item); }

    @PartModels public static List<IPartModel> getModels() { return MODELS.getModels(); }
    @Override public IPartModel getStaticModels() { return MODELS.getModel(isPowered(),isActive()); }
    @Override public boolean requireDynamicRender() { return true; }

    public static boolean canBindHere(P2PTunnelPart<?> target,short frequency) {
        var grid=target.getMainNode().getGrid();
        return grid != null && frequency!=0 && P2PService.get(grid).getInput(frequency) instanceof BeamTunnel;
    }
    public static boolean occupied(P2PTunnelPart<?> target, short frequency) {
        var grid = target.getMainNode().getGrid();
        if (grid == null || frequency == 0) return false;
        var service = P2PService.get(grid);
        return service.getInput(frequency) == target || service.getOutputs(frequency,BeamTunnel.class).anyMatch(t -> t != target);
    }
    @Override public void importSettings(SettingsFrom mode, DataComponentMap settings, Player player) {
        Short frequency = settings.get(AEComponents.EXPORTED_P2P_FREQUENCY);
        if (frequency != null && mode==SettingsFrom.MEMORY_CARD && occupied(this,frequency)) {
            if (player != null) player.displayClientMessage(Component.translatable("message.eotp_core.beam_paired"),true);
            return;
        }
        super.importSettings(mode,settings,player);
    }

    private boolean ready() {
        return getHost()!=null && getSide()!=null && !getBlockEntity().isRemoved()
                && getMainNode().isOnline() && getMainNode().isActive()
                && getHost().getPart(getSide()) == this;
    }
    BeamTunnel paired() {
        if (isOutput() || getFrequency()==0 || !ready() || getInput()!=this) return null;
        return TunnelPolicy.paired(true,false,getFrequency(),getOutputStream().iterator(),
                target -> target!=this && target.isOutput() && target.getFrequency()==getFrequency()
                        && target.getInput()==this && target.ready());
    }
    void transmit(BeamProperties incoming) {
        if (source==null) source = new RelaySource(getLevel(),getBlockEntity().getBlockPos());
        source.emit(LensBeam.turn(incoming,getSide()));
        setVisual(BeamView.collect(source.sections));
    }
    void extinguish() {
        if(source!=null) {
            source.clear();
            source=null;
        }
        setVisual(List.of());
    }
    private void setVisual(List<BeamView> update) {
        if (visual.equals(update)) return;
        visual=update;
        if (getHost()!=null && !getBlockEntity().isRemoved()) getHost().markForUpdate();
    }
    @Override public void removeFromWorld() {
        if (!isClientSide()) BeamRoutes.detach(this);
        super.removeFromWorld();
    }
    @Override protected void onMainNodeStateChanged(IGridNodeListener.State reason) {
        super.onMainNodeStateChanged(reason);
        if (!getMainNode().isOnline() && !isClientSide()) BeamRoutes.detach(this);
    }
    @Override public void writeToStream(RegistryFriendlyByteBuf buf) {
        super.writeToStream(buf);
        buf.writeVarInt(visual.size());
        for (BeamView ray:visual) ray.write(buf);
    }
    @Override public boolean readFromStream(RegistryFriendlyByteBuf buf) {
        boolean base = super.readFromStream(buf);
        int count = buf.readVarInt();
        if (count<0 || count>BeamView.LIMIT) throw new IllegalArgumentException("Invalid optical path size");
        var display = new ArrayList<BeamView>(count);
        for(int i=0;i<count;i++) display.add(BeamView.read(buf));
        boolean changed = !visual.equals(display);
        visual = List.copyOf(display);
        return base || changed;
    }
    @OnlyIn(Dist.CLIENT)
    @Override public void renderDynamic(float partialTick,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        if (!visual.isEmpty()) dev.eotp.core.optical.client.OpticalRays.tunnel(visual,getBlockEntity().getBlockPos(),pose,buffers,partialTick);
    }
}
