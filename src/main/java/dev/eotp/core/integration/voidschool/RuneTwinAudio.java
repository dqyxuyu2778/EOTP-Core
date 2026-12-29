package dev.eotp.core.integration.voidschool;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.sounds.SoundSource;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;

/** One spatial combat track, starting at the exposure already showing for this cast. */
final class RuneTwinAudio extends EntityBoundSoundInstance {
    private static final Set<RuneTwinSequence> STARTED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final int FRAMES_PER_SECOND = 20 * RuneTwinTimeline.FRAMES_PER_TICK;
    private final int elapsedFrames;

    private RuneTwinAudio(RuneTwinSequence sequence, int elapsedFrames) {
        super(FuriosoContent.RUNE_TWIN_AUDIO.get(), SoundSource.PLAYERS, 1f, 1f, sequence, sequence.getId());
        this.elapsedFrames = elapsedFrames;
    }

    static void tick(Iterable<RuneTwinSequence> sequences) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.isPaused()) return;
        for (RuneTwinSequence sequence : sequences) {
            if (sequence.level() != client.level || sequence.isRemoved() || sequence.caster() == null) continue;
            if (STARTED.add(sequence)) {
                int elapsed = (int) sequence.frame(0) - RuneTwinTimeline.FIRST_FRAME;
                client.getSoundManager().play(new RuneTwinAudio(sequence, elapsed));
            }
        }
    }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary buffers, Sound sound, boolean looping) {
        var decoded = super.getStream(buffers, sound, looping);
        if (elapsedFrames == 0) return decoded;
        return decoded.thenApply(source -> new AudioStream() {
            private int skipBytes = Math.round(elapsedFrames * source.getFormat().getSampleRate()
                    / FRAMES_PER_SECOND) * source.getFormat().getFrameSize();

            @Override public AudioFormat getFormat() { return source.getFormat(); }

            @Override public ByteBuffer read(int size) throws IOException {
                // Minecraft's Vorbis decoder can read past a packet boundary; keep its complete tail.
                ByteBuffer data = source.read(size + skipBytes);
                data.position(data.position() + Math.min(data.remaining(), skipBytes));
                skipBytes = 0;
                return data.slice().order(data.order());
            }

            @Override public void close() throws IOException { source.close(); }
        });
    }
}
