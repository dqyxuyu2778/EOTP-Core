package dev.eotp.core.client;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.*;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import java.util.Map;

/** Reuses every vanilla frame and its original animation timing, changing only RGB. */
public record GrayscaleSpriteSource(Map<ResourceLocation,ResourceLocation> textures) implements SpriteSource {
    public static final MapCodec<GrayscaleSpriteSource> CODEC=Codec.unboundedMap(ResourceLocation.CODEC,ResourceLocation.CODEC).fieldOf("textures").xmap(GrayscaleSpriteSource::new,GrayscaleSpriteSource::textures);
    public static final SpriteSourceType TYPE=new SpriteSourceType(CODEC);
    @Override public SpriteSourceType type(){return TYPE;}
    @Override public void run(ResourceManager manager,Output output){
        textures.forEach((source,target)->{
            var resource=manager.getResource(TEXTURE_ID_CONVERTER.idToFile(source)).orElseThrow();
            output.add(target,loader->{
                try(var stream=resource.open();var original=NativeImage.read(stream)){
                    var metadata=resource.metadata();
                    var animation=metadata.getSection(AnimationMetadataSection.SERIALIZER).orElse(AnimationMetadataSection.EMPTY);
                    var gray=original.mappedCopy(abgr->{int r=abgr&255,g=(abgr>>>8)&255,b=(abgr>>>16)&255;int value=(r*54+g*183+b*19)/256;return (abgr&0xFF000000)|value|(value<<8)|(value<<16);});
                    return new SpriteContents(target,animation.calculateFrameSize(gray.getWidth(),gray.getHeight()),gray,metadata);
                }catch(Exception failure){throw new IllegalStateException("Cannot derive vanilla fluid sprite "+source,failure);}
            });
        });
    }
}
