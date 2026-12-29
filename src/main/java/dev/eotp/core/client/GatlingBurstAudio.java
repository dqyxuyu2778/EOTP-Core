package dev.eotp.core.client;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.artifice.GatlingRelease;
import dev.eotp.core.compat.artifice.MagicBulletGun;
import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.item.MagazineContents;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.client.sounds.JOrbisAudioStream;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.FiniteAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.BufferUtils;

final class GatlingBurstAudio {
    private static final Map<Integer, Burst> active = new HashMap<>();
    private static final class Burst {
        Voice voice;
        long due;
        boolean continuous;
    }

    static void shot(LivingEntity shooter, double rateMultiplier) {
        var mc = Minecraft.getInstance();
        long now = shooter.level().getGameTime();
        float speed = (float)Math.clamp(rateMultiplier, .5, 20 / 15.6);
        int timeout = (int)Math.ceil(20 / Math.max(.1,12 * rateMultiplier)) + 2;
        Burst burst = active.get(shooter.getId());
        if (burst != null && (burst.voice.owner != shooter || now > burst.due)) {
            finish(burst, false);
            active.remove(shooter.getId());
            burst = null;
        }
        if (burst == null) {
            burst = new Burst();
            burst.voice = new Voice(shooter, "attack", speed, false);
            mc.getSoundManager().play(burst.voice);
            active.put(shooter.getId(), burst);
        } else if (!burst.continuous) {
            burst.voice.cut();
            burst.continuous = true;
            burst.voice = new Voice(shooter, GunItem.isScoping(shooter) ? "loop" : "intro", speed, true);
            mc.getSoundManager().play(burst.voice);
        }
        burst.due = now + timeout;
    }

    static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        active.values().removeIf(burst -> {
            var owner = burst.voice.owner;
            boolean present = mc.level == owner.level() && owner.isAlive() && !owner.isRemoved();
            boolean local = owner == mc.player;
            var gun = owner.getMainHandItem();
            boolean equipped = gun.is(MagicBulletGun.GATLING.get());
            boolean released = local && (!mc.options.keyAttack.isDown() || mc.screen != null);
            boolean empty = local && !mc.player.hasInfiniteMaterials() && MagazineContents.get(gun).isEmpty();
            if (present && equipped && !released && !empty && !GunItem.isReloading(gun)
                    && mc.level.getGameTime() <= burst.due) return false;
            if (local && present && mc.getConnection() != null)
                PacketDistributor.sendToServer(GatlingRelease.INSTANCE);
            finish(burst, present);
            return true;
        });
    }

    static void remoteRelease(int id) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.getId() == id) return;
        Burst burst = active.remove(id);
        if (burst != null) finish(burst, true);
    }

    private static void finish(Burst burst, boolean tail) {
        // The isolated first report has its own decay, including on a quick tap.
        if (!burst.continuous && tail) return;
        burst.voice.cut();
        if (tail)
            Minecraft.getInstance().getSoundManager().play(new Voice(burst.voice.owner, "tail", 1, false));
    }

    private static final class Voice extends AbstractTickableSoundInstance {
        final LivingEntity owner;
        final boolean sustain;
        final boolean steady;
        Voice(LivingEntity owner, String region, float speed, boolean sustain) {
            super(SoundEvent.createVariableRangeEvent(EOTPCore.id("gatling_burst_" + region)),
                    SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.owner = owner;
            this.sustain = sustain;
            this.steady = region.equals("loop");
            this.pitch = speed;
            updatePosition();
        }
        void updatePosition() {
            x = owner.getX();
            y = owner.getEyeY();
            z = owner.getZ();
        }
        public void tick() {
            if (owner.isRemoved() || Minecraft.getInstance().level != owner.level()) cut();
            else updatePosition();
        }
        void cut() {
            stop();
            Minecraft.getInstance().getSoundManager().stop(this);
        }
        @Override public CompletableFuture<AudioStream> getStream(SoundBufferLibrary library, Sound sound, boolean repeat) {
            if (!sustain) return super.getStream(library, sound, repeat);
            var loop = pcm(library, EOTPCore.id("sounds/gatling_burst_loop.ogg"));
            if (steady) return loop.thenApply(a -> new Recording(a,a));
            return pcm(library, sound.getPath()).thenCombine(loop, Recording::new);
        }
    }

    private record Clip(AudioFormat format, byte[] data) {}
    private static final Map<ResourceLocation, Clip> decoded = new ConcurrentHashMap<>();

    static void preload(ResourceManager resources) throws IOException {
        decoded.clear();
        for (String name : new String[]{"intro", "loop"}) {
            var path = EOTPCore.id("sounds/gatling_burst_" + name + ".ogg");
            try (var input = resources.open(path); var stream = new JOrbisAudioStream(input)) {
                decoded.put(path, readClip(stream));
            }
        }
    }

    private static Clip readClip(FiniteAudioStream stream) throws IOException {
        var bytes = stream.readAll();
        byte[] data = new byte[bytes.remaining()];
        bytes.get(data);
        if (data.length == 0) throw new IOException("Empty gatling audio region");
        return new Clip(stream.getFormat(), data);
    }

    private static CompletableFuture<Clip> pcm(SoundBufferLibrary library, net.minecraft.resources.ResourceLocation path) {
        var clip = decoded.get(path);
        if (clip != null) return CompletableFuture.completedFuture(clip);
        return library.getStream(path, false).thenApply(stream -> {
            try (stream) {
                return readClip((FiniteAudioStream)stream);
            } catch (IOException ex) {
                throw new CompletionException(ex);
            }
        });
    }

    // Streaming across this boundary within a single OpenAL buffer avoids a tick-sized gap.
    private static final class Recording implements AudioStream {
        Clip playing;
        final Clip loop;
        int offset;
        Recording(Clip intro, Clip loop) {
            this.playing = intro;
            this.loop = loop;
        }
        public AudioFormat getFormat() { return playing.format(); }
        public ByteBuffer read(int length) {
            var result = BufferUtils.createByteBuffer(length);
            while (result.hasRemaining()) {
                int n = Math.min(result.remaining(), playing.data().length - offset);
                result.put(playing.data(), offset, n);
                offset += n;
                if (offset == playing.data().length) {
                    playing = loop;
                    offset = 0;
                }
            }
            return result.flip();
        }
        public void close() {}
    }
    private GatlingBurstAudio() {}
}
