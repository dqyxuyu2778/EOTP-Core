package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.ColorParticleOption;

/** One stationary, fullbright impact effect. The outer rays expand as the white core dies. */
final class VoidArsenalImpactParticle extends TextureSheetParticle {
    private final SpriteSet stars;
    private final float red,green,blue;

    VoidArsenalImpactParticle(ClientLevel level,double x,double y,double z,SpriteSet sprites,ColorParticleOption color) {
        super(level,x,y,z);
        stars=sprites;red=color.getRed();green=color.getGreen();blue=color.getBlue();
        lifetime=10;hasPhysics=false;
        setSize(3.8f,3.8f);
        setSprite(stars.get(0,1));
    }

    @Override public void tick() {
        xo=x;yo=y;zo=z;
        if (++age>=lifetime) remove();
    }

    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    @Override public int getLightColor(float partial) { return 0xf000f0; }

    @Override public void render(VertexConsumer vertices,Camera camera,float partial) {
        float ageFraction=Math.min(1,(age+partial)/9.6f);
        float strength=(float)Math.pow(1-ageFraction,1.3);
        setSprite(stars.get(0,1));
        setColor(red,green,blue);alpha=strength;quadSize=.34f+1.61f*ageFraction;
        super.render(vertices,camera,partial);
        setSprite(stars.get(1,1));
        setColor(1,.99f,.95f);alpha=.98f*strength;quadSize=.16f+.73f*(1-ageFraction);
        super.render(vertices,camera,partial);
    }
}
