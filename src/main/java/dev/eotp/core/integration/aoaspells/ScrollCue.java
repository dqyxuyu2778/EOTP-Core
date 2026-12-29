package dev.eotp.core.integration.aoaspells;

import dev.eotp.core.EOTPCore;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** World events only. No client hit claims or separate damage logic. */
record ScrollCue(int design, int event, int owner, int target, int node, Vec3 at, java.util.List<Mark> marks) implements CustomPacketPayload {
    static final int CAST=ScrollArt.CAST, ENTITY=ScrollArt.ENTITY, FLOOR=ScrollArt.FLOOR, BURST=ScrollArt.BURST, PULSE=ScrollArt.PULSE;
    record Mark(int id,Vec3 at) {}
    static final int MAX_MARKS=ScrollRules.MAX_TARGETS;
    static final Type<ScrollCue> TYPE=new Type<>(EOTPCore.id("void_scroll_cue"));
    static volatile boolean visualsReady;
    static Consumer<ScrollCue> receiver=ignored->{};
    @Override public Type<ScrollCue> type(){return TYPE;}
    static void register(RegisterPayloadHandlersEvent e) {
        StreamCodec<RegistryFriendlyByteBuf,ScrollCue> codec=StreamCodec.of(
            (b,s)->{b.writeByte(s.design);b.writeByte(s.event);b.writeVarInt(s.owner);b.writeVarInt(s.target);
                b.writeByte(s.node);b.writeVec3(s.at);b.writeByte(s.marks.size());
                for(Mark m:s.marks){b.writeVarInt(m.id);b.writeVec3(m.at);}
            }, b->{
                int id=b.readUnsignedByte(),kind=b.readUnsignedByte(),owner=b.readVarInt(),target=b.readVarInt(),gate=b.readByte();
                var pos=b.readVec3();
                int size=b.readUnsignedByte();
                if(size>MAX_MARKS)throw new IllegalArgumentException("Too many scroll marks");
                var points=new java.util.ArrayList<Mark>(size);
                for(int i=0;i<size;i++)points.add(new Mark(b.readVarInt(),b.readVec3()));
                return new ScrollCue(id,kind,owner,target,gate,pos,java.util.List.copyOf(points));
            });
        e.registrar("1").playToClient(TYPE,codec,(v,c)->{
            if (ScrollStyle.fromWire(v.design)!=null && v.event<=PULSE && v.node>=-1 && v.node<ScrollOrbit.GATES
                    && Double.isFinite(v.at.lengthSqr()) && v.marks.stream().allMatch(p->Double.isFinite(p.at.lengthSqr()))) receiver.accept(v);
        });
    }
    static void send(ServerLevel level, ScrollStyle design, int event, Entity caster, Entity target, int node, Vec3 at) {
        send(level,design,event,caster,target,node,at,java.util.List.of());
    }
    static void send(ServerLevel level,ScrollStyle design,int event,Entity caster,Entity target,int node,Vec3 at,java.util.List<Mark> marks) {
        if(design==null || at==null || !Double.isFinite(at.lengthSqr()))return;
        var cue=new ScrollCue(design.ordinal(),event,caster==null?0:caster.getId(),target==null?0:target.getId(),node,at,java.util.List.copyOf(marks));
        PacketDistributor.sendToPlayersNear(level,null,at.x,at.y,at.z,96.,cue);
    }
}
