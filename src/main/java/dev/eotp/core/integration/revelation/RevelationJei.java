package dev.eotp.core.integration.revelation;

import dev.eotp.core.EOTPCore;
import java.util.*;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class RevelationJei implements IModPlugin {
    static final RecipeType<AltarRecipe> RITUAL=RecipeType.create("eotp_core","aether_revelation",AltarRecipe.class);
    static final RecipeType<AltarRecipe> CRAFT=RecipeType.create("eotp_core","aether_altar_crafting",AltarRecipe.class);
    static final RecipeType<AltarRecipe> SUMMON=RecipeType.create("eotp_core","aether_altar_summoning",AltarRecipe.class);
    static ItemStack stack(String id){return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)).getDefaultInstance();}
    @Override public ResourceLocation getPluginUid(){return EOTPCore.id("revelation_jei");}
    @Override public void registerCategories(IRecipeCategoryRegistration r){
        var gui=r.getJeiHelpers().getGuiHelper();
        r.addRecipeCategories(new OfferingPage(gui,RITUAL,"title"),new OfferingPage(gui,CRAFT,"craft_title"),
                new OfferingPage(gui,SUMMON,"summon_title"),new MultiblockStructurePage(gui));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r){
        for(var tier:dev.eotp.core.compat.essentiaarray.EssentiaArray.Tier.values()){
            var controller=tier.state(dev.eotp.core.compat.essentiaarray.EssentiaArray.Part.CONTROLLER);
            r.addRecipeCatalyst(controller.getBlock().asItem().getDefaultInstance(),MultiblockStructurePage.TYPE);
        }
        r.addRecipeCatalyst(dev.eotp.core.machine.laser.LaserDrillJei.machineIcon(),MultiblockStructurePage.TYPE);
        r.addRecipeCatalyst(dev.eotp.core.compat.largejar.LargeJar.ITEM.get().getDefaultInstance(),MultiblockStructurePage.TYPE);
        r.addRecipeCatalyst(stack("kubejs:holystone_ritual_altar"),RITUAL,CRAFT,SUMMON,MultiblockStructurePage.TYPE);
    }
    private static mezz.jei.api.runtime.IJeiRuntime runtime;
    @Override public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime r){runtime=r;}
    @Override public void onRuntimeUnavailable(){runtime=null;}
    static void show(int page){
        if(runtime==null)return;
        RecipeType<?> type=switch(page){
            case 0 -> RITUAL;
            case 1 -> CRAFT;
            case 2 -> SUMMON;
            default -> null;
        };
        if(type!=null)runtime.getRecipesGui().showTypes(List.of(type));
    }
    @Override public void registerRecipes(IRecipeRegistration r){
        var connection=Minecraft.getInstance().getConnection();
        if(connection!=null){
            var rows=connection.getRecipeManager().getAllRecipesFor(AltarRecipe.TYPE.get()).stream()
                    .sorted(Comparator.<net.minecraft.world.item.crafting.RecipeHolder<AltarRecipe>>comparingInt(h->h.value().tier())
                            .thenComparing(h->h.id().toString()))
                    .map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
            r.addRecipes(RITUAL,rows.stream().filter(x->x.page()==RitualLogic.Page.REVEAL).toList());
            r.addRecipes(CRAFT,rows.stream().filter(x->x.page()==RitualLogic.Page.CRAFT).toList());
            r.addRecipes(SUMMON,rows.stream().filter(x->x.page()==RitualLogic.Page.SUMMON).toList());
        }
        r.addRecipes(MultiblockStructurePage.TYPE,List.of(MultiblockStructurePage.Structure.values()));
    }
    static final class OfferingPage implements IRecipeCategory<AltarRecipe>{
        private final IDrawable icon;
        private final RecipeType<AltarRecipe> type;
        private final Component title;
        OfferingPage(IGuiHelper gui,RecipeType<AltarRecipe> type,String key){
            this.type=type;
            this.title=Component.translatable("ritual.eotp_core."+key);
            String name=type==RITUAL?"see":type==CRAFT?"craft":"call";
            icon=gui.drawableBuilder(AltarPanel.art(name),0,0,16,16).setTextureSize(16,16).build();
        }
        @Override public RecipeType<AltarRecipe> getRecipeType(){return type;}
        @Override public IDrawable getIcon(){return icon;}
        @Override public Component getTitle(){return title;}
        @Override public int getWidth(){return AltarPanel.JW;}
        @Override public int getHeight(){return AltarPanel.JH;}
        @Override public void setRecipe(IRecipeLayoutBuilder b,AltarRecipe r,IFocusGroup f){
            b.addInputSlot(45,49).addItemStack(stack(r.center().toString()))
                    .addRichTooltipCallback((slot,tip)->tip.clear());
            int[] slots=AltarPanel.SPREAD[r.offerings().size()];
            for(int i=0;i<slots.length;i++){
                int n=slots[i];
                b.addInputSlot(45+AltarPanel.JX[n],49+AltarPanel.JY[n])
                        .addItemStack(stack(r.offerings().get(i).toString())).addRichTooltipCallback((slot,tip)->tip.clear());
            }
            if(r.page()==RitualLogic.Page.REVEAL)
                b.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(AltarPanel.product(r));
            else if(r.page()==RitualLogic.Page.CRAFT)b.addOutputSlot(126,48).addItemStack(AltarPanel.product(r));
        }
        @Override public void draw(AltarRecipe r,IRecipeSlotsView slots,GuiGraphics g,double mx,double my){
            AltarPanel.field(g,r,true,false);
            AltarPanel.center(g,AltarUI.tr("required",List.of("","I","II","III","IV").get(r.tier())),134,12,0xffe6edf8,50);
            AltarPanel.tier(g,122,29,r.tier());
            if(r.page()!=RitualLogic.Page.CRAFT)AltarPanel.result(g,r,134,56);
            AltarPanel.center(g,AltarPanel.name(r),134,78,AltarPanel.tint(r),55);
            AltarPanel.center(g,Component.literal(AltarPanel.seconds(RitualLogic.WINDUP+r.duration())),134,96,0xffbdc3d8,53);
        }
        @Override public void getTooltip(mezz.jei.api.gui.builder.ITooltipBuilder tip,AltarRecipe r,
                                         IRecipeSlotsView slots,double x,double y){
            if(x<109||x>=163)return;
            if(y>=7&&y<37)tip.add(AltarUI.tr("minimum",r.tier()));
            if(y>=40&&y<91 && (r.page()!=RitualLogic.Page.CRAFT||y>=72))tip.add(AltarUI.tr("result_"+r.action()));
            if(y>=92&&y<110)tip.add(AltarUI.tr("duration",RitualLogic.WINDUP,r.duration()));
        }
    }
}
