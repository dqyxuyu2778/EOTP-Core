package dev.eotp.core.integration.aurora;

import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Positional mono effects. The client clock never triggers game events or a delayed replay. */
final class AuroraAudio extends AbstractTickableSoundInstance {
    private static final WeakHashMap<AuroraMaledictus,Long> PLAYED=new WeakHashMap<>();
    private final AuroraMaledictus owner;
    private final long clock;
    private final int mode;

    static void tickEntity(EntityTickEvent.Post e){
        if(!(e.getEntity() instanceof AuroraMaledictus boss) || !boss.level().isClientSide)return;
        int move=boss.current();
        if(move!=AuroraMotion.ASCEND&&move!=AuroraMotion.SKYFALL)return;
        long start=boss.cast().getLong("start");
        long age=boss.level().getGameTime()-start-(move==AuroraMotion.SKYFALL?AuroraClips.LIFT:0);
        if(age<0||age>4||boss.isSilent()||PLAYED.getOrDefault(boss,Long.MIN_VALUE)==start)return;
        PLAYED.put(boss,start);
        Minecraft.getInstance().getSoundManager().play(new AuroraAudio(boss,move,start));
    }
    private AuroraAudio(AuroraMaledictus boss,int move,long start){
        super(SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("eotp_aurora",
                        move==AuroraMotion.SKYFALL?"skyfall":"ascension")),
                SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
        owner=boss;clock=start;mode=move;
        volume=1F;
        follow();
    }
    private void follow(){x=owner.getX();y=owner.getEyeY();z=owner.getZ();}
    @Override public void tick(){
        if(owner.isRemoved()||owner.isSilent()||!owner.isAlive()||owner.level()!=Minecraft.getInstance().level
                ||owner.current()!=mode||owner.cast().getLong("start")!=clock)stop();
        else follow();
    }
}
