package dev.eotp.core.compat.emberae;
import appeng.api.stacks.*;
import appeng.api.client.AEKeyRendering;
import dev.eotp.core.EOTPCore;
import mezz.jei.api.*;
import mezz.jei.api.ingredients.*;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IModIngredientRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.fml.ModList;
import java.util.List;
@JeiPlugin
public final class EmberJeiPlugin implements IModPlugin {
    public static final IIngredientType<EmberKey> EMBER=()->EmberKey.class;
    @Override public ResourceLocation getPluginUid(){return EOTPCore.id("ember_ae");}
    @Override public void registerIngredients(IModIngredientRegistration registration){
        if(!ModList.get().isLoaded("embers"))return;
        registration.register(EMBER,List.of(EmberKey.INSTANCE),new Helper(),new Renderer(),EmberKey.CODEC.codec());
        tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverters.register(new Converter());
    }
    public static final class Converter implements tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverter<EmberKey>{
        @Override public IIngredientType<EmberKey> getIngredientType(){return EMBER;}
        @Override public EmberKey getIngredientFromStack(GenericStack stack){return stack.what() instanceof EmberKey key?key:null;}
        @Override public GenericStack getStackFromIngredient(EmberKey key){return new GenericStack(key,EmberAmounts.UNITS_PER_EMBER);}
    }
    public static final class Helper implements IIngredientHelper<EmberKey>{
        @Override public IIngredientType<EmberKey> getIngredientType(){return EMBER;}
        @Override public String getDisplayName(EmberKey key){return key.getDisplayName().getString();}
        @Override public String getUniqueId(EmberKey key,UidContext context){return "eotp_ember:"+key.getId();}
        @Override public ResourceLocation getResourceLocation(EmberKey key){return key.getId();}
        @Override public EmberKey copyIngredient(EmberKey key){return key;}
        @Override public String getErrorInfo(EmberKey key){return key==null?"null ember":key.getId().toString();}
        @Override public Iterable<Integer> getColors(EmberKey key){return List.of(0xF2A640,0x9B6C2D);}
    }
    public static final class Renderer implements IIngredientRenderer<EmberKey>{
        @Override public void render(GuiGraphics g,EmberKey key){AEKeyRendering.drawInGui(Minecraft.getInstance(),g,0,0,key);}
        @Override public List<Component> getTooltip(EmberKey key,TooltipFlag flag){return List.of(key.getDisplayName());}
    }
}
