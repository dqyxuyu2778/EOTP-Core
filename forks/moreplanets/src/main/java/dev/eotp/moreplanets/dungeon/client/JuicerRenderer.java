package dev.eotp.moreplanets.dungeon.client;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.moreplanets.dungeon.Juicer;
public final class JuicerRenderer extends MobRenderer<Juicer,JuicerModel>{
 public JuicerRenderer(EntityRendererProvider.Context context){super(context,new JuicerModel(context.bakeLayer(DungeonClient.layer("juicer"))),.5F);}
 @Override protected void scale(Juicer entity,PoseStack pose,float partial){pose.translate(0,1.3,0);}
 @Override public ResourceLocation getTextureLocation(Juicer entity){return DungeonClient.texture("juicer");}
}
