package dev.eotp.core.optical;

import java.util.*;
import net.lpcamors.optical.blocks.optical_source.GenericOpticalSourceBlockEntity.BeamSection;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

/** Visuals only. Neither modulator messages nor game state from the remote network are exposed. */
public record BeamView(BlockPos from, BlockPos to, int color, int first, int second, int third, int arcana,
                       int irradiant, int mana, int stars, boolean aluminum, boolean veil) {
    // Use one reserved bit in the RGB word. Existing packets retain their exact length and layout.
    private static final int VEIL = 1 << 27;
    public BeamView(BlockPos from, BlockPos to, int color, int first, int second, int third, int arcana,
                    int irradiant, int mana, int stars, boolean aluminum) {
        this(from, to, color, first, second, third, arcana, irradiant, mana, stars, aluminum, false);
    }
    private static final int ALUMINUM = 1 << 26;
    private static final int PAIR = 1 << 24; // the ordinary wire color is always 24-bit RGB
    private static final int SKY = 1 << 25; // append the 12-bit mask only for stellar rays
    public boolean alloy() { return irradiant>=0 && mana>=0; }
    public static final int LIMIT = 512;
    public boolean triple() { return second >= 0; }
    public boolean enhanced() { return first >= 0 || alloy() || stars != 0 || aluminum || veil; }

    public static BeamView of(BeamSection section) { return of(section,null); }
    static BeamView of(BeamSection section,LensCatalog catalog) {
        var beam = section.beamProperties();
        int a=-1,b=-1,c=-1, rune=-1, irradiant=-1, mana=-1, stars=0;
        boolean aluminum = false, veil = false;
        for(var sig : beam.signal()) {
            var lens = LensBeam.decode(sig,catalog);
            if (lens == null) continue;
            // Keep the independently layered filaments out of the tricolor ribbon slots.
            if (VeilOptics.ATTRIBUTE.equals(lens.attribute())) {
                veil = true;
                continue;
            }
            var star = LensStar.ofAttribute(lens.attribute());
            if (star != null) {
                stars |= star.bit();
                continue;
            }
            if (LensCatalog.ARCANA.equals(lens.attribute())) rune = lens.color();
            if (LensCatalog.MANA_ALUMINUM.equals(lens.attribute())) aluminum = true;
            if (LensCatalog.URANIUM.equals(lens.attribute())) {
                irradiant=lens.bands().getFirst();
                mana=lens.bands().get(1);
                continue;
            }
            if(lens.bands().size()==3) {
                a = lens.bands().getFirst(); b = lens.bands().get(1); c = lens.bands().get(2);
            } else if(b<0) a = lens.bands().getFirst();
        }
        if(!beam.isVisible() && a<0 && irradiant<0 && stars==0 && !veil) return null;
        var rgb=beam.color();
        int tint=(rgb.getX()&255)<<16 | (rgb.getY()&255)<<8 | (rgb.getZ()&255);
        return new BeamView(new BlockPos(section.fromPos()),new BlockPos(section.toPos()),tint,a,b,c,rune,irradiant,mana,stars,aluminum,veil);
    }
    static List<BeamView> collect(List<BeamSection> sections) {
        var result = new ArrayList<BeamView>();
        for (var s : sections) {
            var view = of(s);
            if(view!=null) result.add(view);
            if(result.size()==LIMIT) break;
        }
        return List.copyOf(result);
    }
    void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(from); buf.writeBlockPos(to);
        buf.writeInt(color | (alloy() ? PAIR : 0) | (stars != 0 ? SKY : 0) | (aluminum ? ALUMINUM : 0) | (veil ? VEIL : 0)); buf.writeInt(first);
        if(first>=0) { buf.writeInt(second); buf.writeInt(third); buf.writeInt(arcana); }
        if (alloy()) { buf.writeInt(irradiant); buf.writeInt(mana); }
        if (stars != 0) buf.writeVarInt(stars);
    }
    static BeamView read(FriendlyByteBuf buf) {
        var from = buf.readBlockPos();
        var to = buf.readBlockPos();
        int color=buf.readInt(), a=buf.readInt();
        int b=-1,c=-1,rune=-1,green=-1,blue=-1;
        if (a>=0) { b=buf.readInt(); c=buf.readInt(); rune=buf.readInt(); }
        if ((color & PAIR)!=0) { green=buf.readInt(); blue=buf.readInt(); }
        int stars=(color & SKY)==0 ? 0 : buf.readVarInt() & LensStar.MASK;
        return new BeamView(from,to,color&0xffffff,a,b,c,rune,green,blue,stars,(color & ALUMINUM)!=0,(color & VEIL)!=0);
    }
}
