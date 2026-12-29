package dev.eotp.core.integration.revelation;

import com.lowdragmc.lowdraglib2.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib2.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib2.gui.ui.*;
import com.lowdragmc.lowdraglib2.gui.ui.elements.*;
import com.lowdragmc.lowdraglib2.gui.ui.event.HoverTooltips;
import com.lowdragmc.lowdraglib2.integration.xei.jei.ModularUIRecipeCategory;
import com.lowdragmc.lowdraglib2.utils.data.BlockInfo;
import com.lowdragmc.lowdraglib2.utils.virtuallevel.TrackedDummyWorld;
import java.util.LinkedHashMap;
import java.util.List;
import dev.eotp.core.compat.largejar.LargeJar;
import dev.eotp.core.compat.essentiaarray.EssentiaArray;
import dev.eotp.core.compat.essentiaarray.NexusRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import org.appliedenergistics.yoga.YogaPositionType;

final class MultiblockStructurePage extends ModularUIRecipeCategory<MultiblockStructurePage.Structure> {
    enum Structure { REVELATION_ALTAR, LARGE_SOURCE_JAR, ESSENTIA_ARRAY, FLUID_LASER_DRILL }
    static final RecipeType<Structure> TYPE=RecipeType.create("eotp_core","multiblock_structure_info",Structure.class);
    private final IDrawable icon;
    MultiblockStructurePage(IGuiHelper gui){
        super(recipe->new Page(recipe).ui());
        icon=gui.createDrawableItemStack(RevelationJei.stack("kubejs:holystone_ritual_altar"));
    }
    @Override public RecipeType<Structure> getRecipeType(){return TYPE;}
    @Override public void setRecipe(mezz.jei.api.gui.builder.IRecipeLayoutBuilder layout, Structure structure,
                                    mezz.jei.api.recipe.IFocusGroup focuses) {
        super.setRecipe(layout,structure,focuses);
        if (structure==Structure.FLUID_LASER_DRILL) {
            var inputs=layout.addInvisibleIngredients(mezz.jei.api.recipe.RecipeIngredientRole.INPUT);
            dev.eotp.core.machine.laser.LaserDrillStructure.parts().stream().filter(p->!dev.eotp.core.machine.laser.LaserDrillStructure.isLensOffset(p.offset()))
                    .map(p->p.block()).distinct().forEach(b->inputs.addItemStack(b.asItem().getDefaultInstance()));
            net.minecraft.core.registries.BuiltInRegistries.BLOCK.getTag(dev.eotp.core.machine.laser.LaserDrillStructure.GLASS)
                    .ifPresent(glass->glass.forEach(b->inputs.addItemStack(b.value().asItem().getDefaultInstance())));
        }
        if (structure==Structure.ESSENTIA_ARRAY) {
            var inputs=layout.addInvisibleIngredients(mezz.jei.api.recipe.RecipeIngredientRole.INPUT);
            for(var t:EssentiaArray.Tier.values())t.blocks.values().forEach(b->inputs.addItemStack(b.get().asItem().getDefaultInstance()));
        }
        if (structure==Structure.LARGE_SOURCE_JAR) {
            var ingredients=layout.addInvisibleIngredients(mezz.jei.api.recipe.RecipeIngredientRole.INPUT);
            ingredients.addItemStack(dev.eotp.core.compat.largejar.LargeJar.example(0).getBlock().asItem().getDefaultInstance());
            ingredients.addIngredients(net.minecraft.world.item.crafting.Ingredient.of(net.minecraft.tags.ItemTags.PLANKS));
            layout.addInvisibleIngredients(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT)
                    .addItemStack(dev.eotp.core.compat.largejar.LargeJar.ITEM.get().getDefaultInstance());
        }
    }
    @Override public IDrawable getIcon(){return icon;}
    @Override public int getWidth(){return 168;}
    @Override public int getHeight(){return 148;}
    @Override public Component getTitle(){return Component.translatable("jei.eotp_core.multiblock_structure_info");}

    private static Component tr(String key,Object... args){return Component.translatable("ritual.eotp_core."+key,args);}
    private static <T extends UIElement> T place(UIElement parent,T item,int x,int y,int w,int h){
        item.layout(s->s.setPositionType(YogaPositionType.ABSOLUTE).left(x).top(y).width(w).height(h));
        parent.addChild(item);return item;
    }
    private static UIElement panel(int color){return new UIElement().style(s->s.background(new ColorRectTexture(color)));}
    private static TextElement text(Component value){return new TextElement().setText(value).textStyle(s->s.fontSize(8).textColor(0xffffffff).textShadow(true));}

    private static final class Page {
        private final boolean jar,array,drill;
        Page(Structure structure){ drill=structure==Structure.FLUID_LASER_DRILL; jar=structure==Structure.LARGE_SOURCE_JAR; array=structure==Structure.ESSENTIA_ARRAY; }
        private int tier=1, layer=-1, maxLayer;
        private boolean formed;
        private List<RevelationStructure.Part> caps=List.of();
        private final UIElement root=panel(0xffc6c6c6);
        private final UIElement controls=new UIElement(),materials=new UIElement();
        private final TrackedDummyWorld world=new TrackedDummyWorld();
        private final Scene scene=new Scene(){
            @Override protected void renderBeforeBatchEnd(MultiBufferSource source,float partialTick){
                if(array && formed && layer<0){
                    var pose=new PoseStack();
                    var size=EssentiaArray.Tier.values()[tier-1];
                    pose.translate(.5,size.height*.5,size.radius+.5);
                    NexusRenderer.drawPreview(size,pose,source,net.minecraft.Util.getMillis()/1000.0);
                    return;
                }
                if(caps.isEmpty() || !(source instanceof MultiBufferSource.BufferSource buffers))return;
                var renderer=getRenderer();
                var forward=new Vec3(renderer.getLookAt()).subtract(new Vec3(renderer.getEyePos())).normalize();
                var right=forward.cross(new Vec3(renderer.getWorldUp())).normalize();
                var up=right.cross(forward).normalize();
                var pose=new PoseStack();
                pose.translate(.5,.5,.5);
                double seconds=net.minecraft.Util.getMillis()/1000.0;
                for(boolean core:List.of(true,false)){
                    for(var cap:caps){
                        PillarLightRenderer.orbSprite(pose,buffers,right,up,PillarLightRenderer.center(cap,seconds),cap.tier(),seconds,core);
                    }
                }
            }
            @Override public HoverTooltips collectHoverTooltips(){
                var hit=getLastHoverPosFace();
                if(hit==null)return HoverTooltips.empty();
                var pos=hit.pos();var state=world.getBlockState(pos);
                if(state.isAir())return HoverTooltips.empty();
                if(drill && dev.eotp.core.machine.laser.LaserDrillStructure.isLensOffset(pos))return HoverTooltips.empty().append(Component.translatable("structure.eotp_core.drill.lens"));
                var label=jar && state.is(net.minecraft.tags.BlockTags.PLANKS)
                        ? Component.translatable("structure.eotp_core.any_planks") : state.getBlock().getName();
                return HoverTooltips.empty().append(label);
            }
        };
        ModularUI ui(){
            root.layout(s->s.width(168).height(148));
            place(root,panel(0xff555555),2,20,107,124);
            place(root,panel(0xffadb0c4),3,21,105,122);
            place(root,scene,3,21,105,122);
            scene.createScene(world).useOrtho().setOrthoRange(.65f).setCameraYawAndPitch(32,33)
                    .setRenderFacing(false).setShowHoverBlockTips(false);
            place(root,controls,0,0,168,18);
            place(root,materials,110,20,58,125);
            refresh();
            return ModularUI.of(UI.of(root));
        }
        void button(int x,String symbol,boolean enabled,Runnable action){
            place(controls,makeButton(Component.literal(symbol),enabled,action),x,2,14,14);
        }
        private static Button makeButton(Component caption,boolean enabled,Runnable action){
            var button=new Button().setText(caption).textStyle(s->s.fontSize(8).textColor(0xffffffff).textShadow(true));
            button.setOnClick(e->{if(enabled)action.run();});
            button.setActive(enabled);
            return button;
        }
        void refresh(){
            var parts=drill ? dev.eotp.core.machine.laser.LaserDrillStructure.parts().stream()
                    .map(p->new RevelationStructure.Part(p.offset(),p.block().defaultBlockState(),1,false)).toList()
                    : array ? EssentiaArray.Tier.values()[tier-1].plan().stream()
                    .map(p->new RevelationStructure.Part(p.relativePos().above(),p.targetState().setValue(cn.dancingsnow.neoecoae.blocks.NEBlock.FORMED,formed),tier,false)).toList() : jar ? java.util.stream.IntStream.range(0,36).mapToObj(i->new RevelationStructure.Part(
                    dev.eotp.core.compat.largejar.LargeJar.offset(i),dev.eotp.core.compat.largejar.LargeJar.example(i),1,false)).toList()
                    : RevelationStructure.parts(Rotation.NONE).stream().filter(p->p.tier()<=tier).toList();
            maxLayer=parts.stream().mapToInt(p->p.offset().getY()).max().orElse(0);
            layer=Math.min(layer,maxLayer);
            var inventory=new LinkedHashMap<Block,Integer>();
            var positions=new java.util.ArrayList<BlockPos>();
            world.clear();
            caps=formed && !jar && !array ? parts.stream().filter(p->p.cap() && (layer<0 || p.offset().getY()==layer)).toList() : List.of();
            for(int i=0;i<parts.size();i++){
                var part=parts.get(i);
                inventory.merge(part.state().getBlock(),1,Integer::sum);
                if(layer<0||part.offset().getY()==layer){
                    var state=formed && jar ? LargeJar.formedPart(i) : part.state();
                    if(!formed || !part.cap())world.addBlock(part.offset(),BlockInfo.fromBlockState(state));
                    positions.add(part.offset());
                }
            }
            scene.setRenderedCore(positions);
            // LDLib defaults to a square root fit. Reserve the entire rotated envelope.
            if(array)scene.setZoom((tier==1?16f:24f)/.65f);
            controls.clearAllChildren();materials.clearAllChildren();
            if (drill) {
                place(controls,text(dev.eotp.core.machine.laser.FluidLaserDrill.title()),4,5,82,12);
            } else if (jar) {
                var title=text(Component.translatable("block.eotp_core.large_source_jar"));
                place(controls,title,4,5,78,12);
                title.style(st->st.tooltips(Component.translatable("structure.eotp_core.form_jar")));
            } else {
                button(2,"−",tier>1,()->{tier--;refresh();});
                var tierLabel=text(tr("tier",tier));
                if(array)tierLabel.style(style->style.tooltips(EssentiaArray.Tier.values()[tier-1].state(EssentiaArray.Part.CONTROLLER).getBlock().getName()));
                place(controls,tierLabel,19,5,45,12);
                button(62,"+",tier<(array?2:RevelationStructure.TIERS),()->{tier++;refresh();});
            }
            button(87,"−",layer>=0,()->{layer--;refresh();});
            place(controls,text(layer<0?tr("layers_all"):tr("layer",layer+1)),104,5,46,12);
            button(152,"+",layer<maxLayer,()->{layer++;refresh();});
            place(materials,text(tr("materials")),1,1,57,12);
            int index=0;
            for(var entry:inventory.entrySet()){
                int x=index%3*19,y=15+index/3*19;
                var cell=place(materials,panel(0xff8b8b8b),x,y,18,18);
                var item=entry.getKey().asItem().getDefaultInstance();
                var image=new UIElement().style(s->s.background(new ItemStackTexture(item)));
                place(cell,image,1,1,16,16);
                var tip=(jar || drill) ? Component.translatable("structure.eotp_core.count",entry.getValue()) : tr("material_count",tier,entry.getValue());
                var name=drill && entry.getKey()==net.minecraft.world.level.block.Blocks.GLASS ? Component.translatable("structure.eotp_core.drill.lens") : jar && entry.getKey()==net.minecraft.world.level.block.Blocks.OAK_PLANKS
                        ? Component.translatable("structure.eotp_core.any_planks") : entry.getKey().getName();
                image.style(s->s.tooltips(name,tip));
                cell.style(s->s.tooltips(name,tip));
                var count=text(Component.literal(entry.getValue().toString())).textStyle(s->s.fontSize(array && entry.getValue()>=100?5:7).textColor(0xffffffff));
                count.style(s->s.tooltips(name,tip));
                place(cell,count,array && entry.getValue()>=100?0:entry.getValue()>=10?8:11,10,array?18:10,8);index++;
            }
            var blocks=place(materials,text(tr("blocks",parts.size())),1,97,57,12);
            if(!jar && !drill)blocks.style(s->s.tooltips(tr("block_count_tip",tier)));
            var types=place(materials,text(tr("types",inventory.size())),1,111,40,12);
            if(!jar && !drill)types.style(s->s.tooltips(tr("type_count_tip")));
            if(drill)return;
            var toggle=makeButton(Component.literal(formed?"●":"○"),true,()->{formed=!formed;refresh();});
            toggle.style(s->s.tooltips(Component.translatable(formed?"structure.eotp_core.formed_on":"structure.eotp_core.formed_off")));
            place(materials,toggle,42,110,14,14);
        }
    }
}
