package dev.eotp.core.client;
import com.google.gson.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.locale.Language;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import java.nio.file.*;
import java.io.*;
@EventBusSubscriber(modid="eotp_core",value=Dist.CLIENT)
public final class RegistryAudit {
 private static boolean done;
 @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
  if(done||!Boolean.getBoolean("eotp.audit"))return;
  var mc=Minecraft.getInstance();if(mc.getOverlay()!=null||(mc.screen==null&&mc.level==null))return;
  done=true;
  try {
   var report=new JsonObject();var items=new JsonArray();var fluids=new JsonArray();
   // Full item auditing needs server-side configs, which are absent at the title screen.
   if(mc.level!=null){
   for(var item:BuiltInRegistries.ITEM){
    var obj=new JsonObject();var stack=item.getDefaultInstance();
    obj.addProperty("id",BuiltInRegistries.ITEM.getKey(item).toString());
    obj.addProperty("class",item.getClass().getName());obj.addProperty("name",Language.getInstance().getOrDefault(item.getDescriptionId()));
    obj.addProperty("use",stack.getUseAnimation().name());
    var rem=stack.getCraftingRemainingItem();obj.addProperty("remainder",rem.isEmpty()?"":BuiltInRegistries.ITEM.getKey(rem.getItem()).toString());
    items.add(obj);
   }
   for(var fluid:BuiltInRegistries.FLUID){
    var obj=new JsonObject();obj.addProperty("id",BuiltInRegistries.FLUID.getKey(fluid).toString());
    obj.addProperty("name",fluid.getFluidType().getDescription().getString());
    obj.addProperty("source",fluid.isSource(fluid.defaultFluidState()));
    obj.addProperty("color",IClientFluidTypeExtensions.of(fluid).getTintColor());fluids.add(obj);
   }
   }
   report.add("items",items);report.add("fluids",fluids);
   var sources=new JsonArray();
   for(var res:mc.getResourceManager().getResourceStack(ResourceLocation.fromNamespaceAndPath("betterend","lang/zh_cn.json"))){
    var src=new JsonObject();src.addProperty("pack",res.sourcePackId());var values=new JsonObject();
    try(var reader=res.openAsReader()){
     for(var entry:JsonParser.parseReader(reader).getAsJsonObject().entrySet()){
      var pair=new JsonObject();pair.addProperty("resource",entry.getValue().getAsString());
      pair.addProperty("display",Language.getInstance().getOrDefault(entry.getKey()));values.add(entry.getKey(),pair);
     }
    }
    src.add("values",values);sources.add(src);
   }
   report.add("betterend",sources);
   var target=FMLPaths.GAMEDIR.get().resolveSibling("EOTP_core").resolve(mc.level==null ? "verification/betterend-language/runtime.json" : "verification/catalog/runtime.json");
   Files.createDirectories(target.getParent());Files.writeString(target,new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(report));
   System.out.println("EOTP_AUDIT_COMPLETE "+target);
  }catch(Exception e){e.printStackTrace();}
 }
}


