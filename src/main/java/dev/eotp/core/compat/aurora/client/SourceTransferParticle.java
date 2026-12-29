package dev.eotp.core.compat.aurora.client;

import com.hollingsworth.arsnouveau.client.particle.ParticleGlow;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.aurora.SpecialSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid=EOTPCore.MOD_ID, value=Dist.CLIENT)
public final class SourceTransferParticle extends NoRenderParticle {
    private final Vec3 start, target, axis, side, up;
    private final BlockPos targetBlock;
    private final SpriteSet sprites;
    private final SpecialSource kind;
    private Vec3 velocity = Vec3.ZERO;

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        for (var kind : SpecialSource.all()) {
            event.registerSpriteSet(kind.transfer(), sprites ->
                    (type, level, x,y,z, dx,dy,dz) -> new SourceTransferParticle(level,x,y,z,dx,dy,dz,sprites,kind));
        }
    }

    private SourceTransferParticle(ClientLevel level, double x, double y, double z,
                                   double dx, double dy, double dz, SpriteSet sprites, SpecialSource kind) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.kind = kind;
        start = new Vec3(x, y, z);
        target = start.add(dx, dy, dz);
        targetBlock = BlockPos.containing(target);
        axis = target.subtract(start).normalize();
        Vec3 reference = Math.abs(axis.y) > .9 ? new Vec3(1,0,0) : new Vec3(0,1,0);
        side = axis.cross(reference).normalize();
        up = side.cross(axis);
        lifetime = 500;
    }

    @Override public void tick() {
        if (++age > lifetime || targetBlock.equals(BlockPos.containing(x, y, z))) {
            remove();
            return;
        }
        // Same steering and samples per block as the native EntityFollowProjectile.
        Vec3 toTarget = target.subtract(x, y, z);
        double distance = toTarget.length();
        double weight = .9 * Math.max(0, 1 - distance / 3);
        velocity = velocity.scale(.9 - weight).add(toTarget.scale(.3 * (.1 + weight) / distance));
        Vec3 head = new Vec3(x, y, z).add(velocity);
        setPos(head.x, head.y, head.z);
        if (age == 1) return;
        double density = velocity.length() * 8;
        for (int sample = 0; sample <= density; sample++) {
            Vec3 point = head.add(velocity.scale(sample / density));
            double u = point.subtract(start).dot(axis);
            Vec3 drift = new Vec3(jitter(), jitter(), jitter());
            double mix = .5 + .5 * Math.sin(1.9 * u);
            if (kind.custom()) {
                customTrail(point,drift,u,sample==0);
                continue;
            }
            boolean steam = kind == SpecialSource.STEAM;
            if (kind == SpecialSource.RADIATION) {
                double wave = .5 + .5*Math.cos(7.2*u);
                shade(point, drift, 0x275c34, .229F,.77F,31);
                glow(point, drift, 111+110*wave,219+30*wave,27+51*wave,.17F+.028F*(float)wave,.89F,32);
                if (wave>.66 && sample==1) glow(point,drift,255,255,181,.064F,.84F,18);
            } else if (kind == SpecialSource.CREEPONIA) {
                // Compressed dark-green knots with short, outward, square-looking flickers.
                double pulse = Math.pow(.5+.5*Math.cos(8.2*u), 3);
                shade(point,drift,0x102b19,.237F,.94F,32);
                glow(point,drift,30+119*pulse,169+78*pulse,43+31*pulse,.144F+.055F*(float)pulse,.93F,28);
            } else if (kind == SpecialSource.CELEBRATION) {
                // A crimson comet with hot golden knots, following the Ars transfer path.
                double flare = .5 + .5 * Math.cos(u * 5.4);
                glow(point, drift, 255, 40 + 155 * flare, 57 + 15 * flare,
                        .17F + .055F * (float)flare, .91F, 26);
            } else if (kind == SpecialSource.FERMENTATION) {
                // Thick amber beads with a dark wine-coloured wake. Keep the head on the native path.
                double bead = .5 + .5 * Math.cos(7.4 * u);
                glow(point,drift,194+60*bead,54+87*bead,48-8*bead,.16f+.098f*(float)bead,.94f,32);
            } else if (kind == SpecialSource.BUBBLE) glow(point,drift,253,93+92*mix,187+66*mix,.24f,1f,32);
            else if (kind == SpecialSource.DRAGON) glow(point,drift,255,81+97*mix,27+90*mix,.25f,1f,36);
            else glow(point, drift, steam ? 96 : 22 + 130*mix, steam ? 170 : 205 - 156*mix,
                    steam ? 213 : 130 + 99*mix, .25f, 1f, 36);
            if (sample == 0) emitTail(point, drift, u);
        }
    }

    private void customTrail(Vec3 point,Vec3 drift,double u,boolean head) {
        var spec = kind.definition();
        double phase = u*4.8 - age*.21;
        int color = spec.color(), accent = spec.highlight();
        switch (spec.trail()) {
            case HELIX -> {
                var radius = side.scale(.090*Math.cos(phase)).add(up.scale(.090*Math.sin(phase)));
                shade(point.add(radius),drift,color,.195f,.94f,25);
                shade(point.subtract(radius),drift,accent,.123f,.84f,21);
            }
            case PULSE -> {
                float amplitude = (float)Math.pow(.5 + .5*Math.cos(phase*1.35),3);
                shade(point,drift,color,.14f+.13f*amplitude,.92f,27);
                if (amplitude>.68f) shade(point,drift,accent,.153f,.91f,19);
                if (head && age%4==0) for (int i=0;i<6;i++) {
                    double a=i*Math.PI/3;
                    Vec3 out=side.scale(.045*Math.cos(a)).add(up.scale(.045*Math.sin(a)));
                    shade(point.add(out),out,accent,.078f,.85f,14);
                }
            }
            case SPARK -> {
                Vec3 ray = side.scale(Math.sin(phase*2.4)).add(up.scale(Math.cos(phase*1.7)));
                shade(point.add(ray.scale(.035)),drift,color,.226f,.92f,23);
                if (head) {
                    shade(point,ray.scale(.06),accent,.11f,.97f,12);
                    shade(point,ray.scale(-.038),accent,.075f,.76f,17);
                }
            }
        }
    }

    private double jitter() {
        return .0125 * (random.nextFloat() - .5);
    }

    private void emitTail(Vec3 point, Vec3 drift, double u) {
        if (kind == SpecialSource.RADIATION) {
            if (age%4 != 1) return;
            for (int i=0; i<3; i++) {
                double angle = i*2*Math.PI/3 + u*.92 + .38;
                Vec3 ray = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
                Vec3 q = point.subtract(axis.scale(.045)).add(ray.scale(.05));
                Vec3 v = ray.scale(.025+.008*random.nextFloat()).subtract(axis.scale(.009));
                shade(q,v,0x62ad20,.134F,.96F,26);
                glow(q,v,233,255,145,.055F,.97F,24);
                glow(q,v,i==0?237:155,i==0?241:246,i==0?133:58,.082F,.81F,21);
                for (int sign=-1; sign<=1; sign+=2) {
                    double phi=angle+.53*sign;
                    Vec3 fork=side.scale(Math.cos(phi)).add(up.scale(Math.sin(phi)));
                    shade(q.add(ray.scale(.114)),fork.scale(.014),sign>0 ? 0xe3fe73 : 0x63d24e,.056F,.92F,16);
                }
            }
        } else if (kind == SpecialSource.CREEPONIA) {
            if (age%5 != 2) return;
            for (int i=0; i<4; i++) {
                double angle = Math.PI*(.25+i*.5);
                Vec3 ray = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
                Vec3 v = ray.scale(.018).subtract(axis.scale(.008));
                shade(point.add(ray.scale(.062)),v,0x17391a,.105F,1F,21);
                glow(point.add(ray.scale(.085)),v,129,240,65,.071F,.97F,17);
            }
        } else if (kind == SpecialSource.CELEBRATION) {
            if (age % 6 == 2) celebrationStars(point, u);
        } else if (kind == SpecialSource.FERMENTATION) {
            // Foam peels off in pairs as the heavier lees fall behind the main stream.
            double roll = Math.sin(5.6*u);
            Vec3 wake = point.subtract(axis.scale(.08)).add(side.scale(.055*roll));
            Minecraft.getInstance().particleEngine.add(new WineDrop(level, wake.add(0,-.112,0),
                    drift.add(0,-.016,0), sprites));
            if (Math.cos(7.4*u) > .1) {
                Vec3 cap = wake.add(0,.060,0);
                glow(cap,drift.add(.002,.013,0),255,215,126,.105f,.80f,19);
                glow(cap.subtract(side.scale(.095)),drift.add(-.002,.005,0),255,169,64,.068f,.73f,14);
            }
        } else if (kind == SpecialSource.BUBBLE) {
            Vec3 rim = up.scale(.072*Math.sin(u*6)).add(side.scale(.072*Math.cos(u*6)));
            glow(point.add(rim),drift.add(0,.008,0),255,203,248,.115f,.76f,21);
        } else if (kind == SpecialSource.DRAGON) {
            Vec3 ember = point.add(up.scale(.046*Math.sin(u*5))).add(side.scale(.046*Math.cos(u*5)));
            glow(ember,drift.add(0,.008,0),217,65,100,.12f,.72f,20);
        } else if (kind == SpecialSource.STEAM) {
            Vec3 origin = point.subtract(axis.scale(.045)).add(0, .03, 0);
            Vec3 rise = axis.scale(.001).add(0,.008,0).add(side.scale(.004*Math.sin(u*4)));
            Minecraft.getInstance().particleEngine.add(new SteamWisp(level, origin, rise, sprites));
        } else {
            Vec3 offset = up.scale(.055*Math.sin(u*4)).add(side.scale(.055*Math.cos(u*4)));
            glow(point.subtract(offset), drift, 42,229,163, .11f,.64f,22);
            glow(point.add(offset), drift, 177,97,250, .11f,.64f,22);
        }
    }

    // One short spray at a time. The two fans open sideways even when the jars are stacked.
    private void celebrationStars(Vec3 point, double u) {
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4 + u * .57;
            Vec3 ray = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            Vec3 v = ray.scale((i & 1) == 0 ? .034 : .024).subtract(axis.scale(.014));
            int rgb = switch (i % 4) {
                case 1 -> 0xff365f;
                case 3 -> 0x52efd1;
                default -> 0xffcf59;
            };
            Minecraft.getInstance().particleEngine.add(
                    new CelebrationSpark(level, point.add(ray.scale(.04)), v, sprites, rgb));
        }
    }

    private static final class CelebrationSpark extends ParticleGlow {
        CelebrationSpark(ClientLevel level, Vec3 p, Vec3 v, SpriteSet sprites, int rgb) {
            super(level, p.x, p.y, p.z, v.x, v.y, v.z,
                    (rgb >> 16) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F,
                    .97F, .123F, 26, sprites, false);
            gravity = .0028F / (.04F * .98F);
        }

        @Override public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }

    private void glow(Vec3 p, Vec3 drift, double r, double g, double b, float size, float alpha, int ageParameter) {
        Particle mote = new ParticleGlow(level, p.x,p.y,p.z, drift.x,drift.y,drift.z,
                (float)(r/255), (float)(g/255), (float)(b/255), alpha,size,ageParameter, sprites,false);
        Minecraft.getInstance().particleEngine.add(mote);
    }

    // Standard alpha blending keeps the wine colour on snow and pale stone.
    // The main thread and the foam still use the native additive Ars render type.
    private void shade(Vec3 p, Vec3 v, int rgb, float size, float alpha, int ticks) {
        Minecraft.getInstance().particleEngine.add(new ParticleGlow(level,p.x,p.y,p.z,v.x,v.y,v.z,
                (rgb>>16&255)/255F,(rgb>>8&255)/255F,(rgb&255)/255F,alpha,size,ticks,sprites,false) {
            @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
        });
    }

    private static final class WineDrop extends ParticleGlow {
        WineDrop(ClientLevel level, Vec3 p, Vec3 velocity, SpriteSet sprites) {
            super(level, p.x,p.y,p.z, velocity.x,velocity.y,velocity.z,
                    139f/255,29f/255,57f/255, .96f,.165f,27, sprites,false);
            gravity = .0016f / (.04f * .98f);
        }

        @Override public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }

    private static final class SteamWisp extends ParticleGlow {
        SteamWisp(ClientLevel level, Vec3 p, Vec3 drift, SpriteSet sprites) {
            super(level, p.x,p.y,p.z, drift.x,drift.y,drift.z, 163f/255,209f/255,229f/255,
                    .45f,.18f,32, sprites,false);
            gravity = -.0007f / (.04f * .98f);
        }
    }
}
