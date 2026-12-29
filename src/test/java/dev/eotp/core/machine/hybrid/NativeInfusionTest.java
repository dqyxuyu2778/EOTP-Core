package dev.eotp.core.machine.hybrid;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.aspect.Aspect;
import com.leclowndu93150.thaumaturge.content.equipment.InfusionEnchantmentHelper;
import com.leclowndu93150.thaumaturge.content.equipment.InfusionEnchantments;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.api.items.InfusionEnchantment;
import com.leclowndu93150.thaumaturge.content.infusion.*;
import dev.eotp.core.progression.mixin.OriginalMatrixAccess;
import java.lang.reflect.Modifier;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class NativeInfusionTest {
    static RegistryAccess regs;
    static final ResourceLocation KEY = ResourceLocation.parse("thaumaturge:infusion/test");
    @BeforeAll static void bootstrap() {
        if (net.neoforged.fml.loading.LoadingModList.get()==null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        regs = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    static HybridRecipe.Input staged() {
        return new HybridRecipe.Input(new ItemStack(Items.IRON_SWORD),
                List.of(new ItemStack(Items.GOLD_INGOT),new ItemStack(Items.DIAMOND)),List.of());
    }
    static InfusionRecipe recipe() {
        return new InfusionRecipe(Ingredient.of(Items.IRON_SWORD), List.of(Ingredient.of(Items.DIAMOND),
                Ingredient.of(Items.GOLD_INGOT)),AspectList.EMPTY,3,new ItemStack(Items.DIAMOND_SWORD),Optional.empty());
    }

    @Test void normalMatrixMatchesTheSameRealStacksIrrespectiveOfPedestalOrder() {
        var physical = staged();
        var input = NativeInfusion.input(physical);
        var recipe = recipe();
        assertTrue(recipe.matches(input,null));
        assertEquals(2,recipe.jobComponents(input).size());
        assertTrue(recipe.jobResult(input,RandomSource.create(8),regs).is(Items.DIAMOND_SWORD));
        assertEquals(3,recipe.jobInstability(input));
        assertNotSame(physical.catalyst(),input.catalyst());
        assertNotSame(physical.items().get(0),input.components().get(0));
        assertFalse(recipe.matches(new InfusionInput(input.catalyst(),List.of(input.components().get(0))),null));
        assertFalse(recipe.matches(new InfusionInput(input.catalyst(),List.of(input.components().get(0),input.components().get(0))),null));
    }

    @Test void nativeFallbackCannotBypassFluidsOrInventMissingPhysicalStacks() {
        var a=staged();
        assertNull(NativeInfusion.input(new HybridRecipe.Input(a.catalyst(),a.items(),List.of(new FluidStack(Fluids.WATER,1)))));
        assertNull(NativeInfusion.input(new HybridRecipe.Input(a.catalyst(),List.of(),List.of())));
        assertNull(NativeInfusion.input(new HybridRecipe.Input(ItemStack.EMPTY,a.items(),List.of())));
        assertNull(NativeInfusion.input(new HybridRecipe.Input(a.catalyst(),List.of(new ItemStack(Items.DIAMOND,2)),List.of())));
        assertNull(NativeInfusion.input(new HybridRecipe.Input(a.catalyst(),List.of(ItemStack.EMPTY),List.of())));
    }

    @Test void nativeCatalystPatchRetainsDamageAndCustomData() {
        var a=staged();
        a.catalyst().setDamageValue(23);
        a.catalyst().set(DataComponents.REPAIR_COST,7);
        var input=NativeInfusion.input(a);
        var patch=DataComponentPatch.builder().set(DataComponents.CUSTOM_NAME,Component.literal("charged")).build();
        var recipe=new InfusionRecipe(Ingredient.of(Items.IRON_SWORD), List.of(Ingredient.of(Items.DIAMOND),
                Ingredient.of(Items.GOLD_INGOT)),AspectList.EMPTY,3,Optional.empty(),Optional.of(patch),Optional.empty());
        var result=recipe.jobResult(input,RandomSource.create(8),regs);
        assertEquals(23,result.getDamageValue());
        assertEquals(7,(int)result.get(DataComponents.REPAIR_COST));
        assertEquals("charged",result.getHoverName().getString());
        assertFalse(a.catalyst().has(DataComponents.CUSTOM_NAME));
    }

    @Test void originalInvokerTargetsAreStaticAndVanillaWearIsProportional() throws Exception {
        for (var invoker : OriginalMatrixAccess.class.getDeclaredMethods()) {
            String target = switch (invoker.getName()) {
                case "eotp$makeJob" -> "createCraftJob";
                case "eotp$keepWear" -> "preserveCatalystDamage";
                case "eotp$researchName" -> "researchName";
                default -> throw new IllegalStateException();
            };
            var m = BlockEntityInfusionMatrix.class.getDeclaredMethod(target,invoker.getParameterTypes());
            assertTrue(Modifier.isStatic(m.getModifiers()));
            assertEquals(invoker.getReturnType(),m.getReturnType());
        }
        var preserve=BlockEntityInfusionMatrix.class.getDeclaredMethod("preserveCatalystDamage",ItemStack.class,ItemStack.class);
        preserve.setAccessible(true);
        var source=new ItemStack(Items.IRON_SWORD); source.setDamageValue(source.getMaxDamage()/2);
        var out=new ItemStack(Items.DIAMOND_SWORD);
        var scored=(ItemStack)preserve.invoke(null,out,source);
        assertEquals(out.getMaxDamage()/2,scored.getDamageValue());
        assertEquals(0,out.getDamageValue());
        out.setDamageValue(9);
        assertEquals(9,((ItemStack)preserve.invoke(null,out,source)).getDamageValue());
    }

    @Test void nativeReplayPersistsOriginalResultPlayerAndPositionIdentityBeyondCustomTwelveSlotLimit() {
        var main = new ItemStack(Items.IRON_SWORD);
        main.setDamageValue(7);
        var player = UUID.randomUUID();
        var output = new ItemStack(Items.DIAMOND_SWORD);
        output.set(DataComponents.CUSTOM_NAME,Component.literal("one roll only"));
        var stands = new ArrayList<BlockPos>();
        var items = new ArrayList<ItemStack>();
        for (int i=0;i<14;i++) {
            stands.add(new BlockPos(i-7,-2,2));
            items.add(new ItemStack(Items.GOLD_INGOT));
        }
        var work = new InfusionCraftJob(items,AspectList.EMPTY,output,main,9,Optional.of(player),AspectList.EMPTY);
        var job = HybridJob.ordinary(KEY,stands,new NativeInfusion(work,items,"test-definition"));
        for (int i=0; i<11; i++) assertEquals(stands.get(i), job.nextStand());
        var saved = job.save(regs);
        var loaded = HybridJob.load(saved,BlockPos.ZERO,regs);
        assertNotNull(loaded);
        assertEquals(KEY,loaded.id);
        assertEquals(11,loaded.streamed());
        assertEquals(player,loaded.ordinary.work.player().orElseThrow());
        assertTrue(ItemStack.matches(output,loaded.ordinary.work.result()));
        assertEquals(9,loaded.ordinary.work.instability());
        var setup = new HybridRecipe.Input(main,items,List.of());
        assertTrue(loaded.ordinary.sameInputs(setup));
        main.setDamageValue(8);
        assertFalse(loaded.ordinary.sameInputs(setup));
        main.setDamageValue(7);
        items.get(1).set(DataComponents.CUSTOM_NAME,Component.literal("swapped"));
        assertFalse(loaded.ordinary.sameInputs(setup));
        assertFalse(loaded.ordinary.matches(null,setup,null));
        saved.getCompound("Thaumaturge").remove("Work");
        assertNull(HybridJob.load(saved,BlockPos.ZERO,regs));
    }

    @Test void recipeKindsUseTheirOwnNativeInputAndRemainderRules() {
        assertTrue(NativeInfusion.remainder(new ItemStack(Items.WATER_BUCKET)).is(Items.BUCKET));
        assertTrue(NativeInfusion.remainder(new ItemStack(Items.GOLD_INGOT)).isEmpty());
        var catalyst=Ingredient.of(Items.IRON_CHESTPLATE);
        var parts=List.of(Ingredient.of(Items.DIAMOND));
        var ench=new InfusionEnchantmentRecipe(InfusionEnchantment.ARCING,parts,AspectList.EMPTY,catalyst,Optional.empty());
        var runic=new InfusionRunicAugmentRecipe(parts,Ingredient.of(Items.EMERALD),AspectList.EMPTY,catalyst,Optional.empty());
        assertFalse(ench.matches(new InfusionInput(ItemStack.EMPTY,List.of()),null));
        assertTrue(InfusionRunicAugmentRecipe.isShieldable(new ItemStack(Items.IRON_CHESTPLATE)));
        assertFalse(runic.matches(new InfusionInput(new ItemStack(Items.DIRT),List.of()),null));
        assertTrue(InfusionJobRecipe.class.isInstance(ench));
        assertTrue(InfusionJobRecipe.class.isInstance(runic));
    }

    @Test void paysNativeBillOnceAndRejectsChangedRecipeDefinitionsAfterReload() {
        var aspects = new MappedRegistry<IAspect>(IAspect.REGISTRY_KEY,com.mojang.serialization.Lifecycle.stable());
        var aer=ResourceLocation.parse("thaumaturge:aer");
        Registry.register(aspects,aer,new Aspect("aer",0xffee22,List.of(),Optional.empty(),aer,1));
        aspects.freeze();
        var air=aspects.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(IAspect.REGISTRY_KEY,aer));
        var lookup = new RegistryAccess.ImmutableRegistryAccess(List.of(aspects,BuiltInRegistries.ITEM,
                BuiltInRegistries.DATA_COMPONENT_TYPE,BuiltInRegistries.RECIPE_SERIALIZER));
        var serializers=(MappedRegistry<net.minecraft.world.item.crafting.RecipeSerializer<?>>)BuiltInRegistries.RECIPE_SERIALIZER;
        var id=ResourceLocation.parse("thaumaturge:infusion");
        if (!serializers.containsKey(id)) {
            serializers.unfreeze();
            try { Registry.register(serializers,id,InfusionRecipe.SERIALIZER); }
            finally { serializers.freeze(); }
        }
        var cost=AspectList.EMPTY.add(air,10);
        var physical=staged();
        var input=NativeInfusion.input(physical);
        var recipe=new InfusionRecipe(Ingredient.of(Items.IRON_SWORD),List.of(Ingredient.of(Items.GOLD_INGOT),
                Ingredient.of(Items.DIAMOND)),cost,3,new ItemStack(Items.DIAMOND_SWORD),Optional.empty());
        var work = new InfusionCraftJob(recipe.jobComponents(input),cost,recipe.jobResult(input,RandomSource.create(9),lookup),
                input.catalyst(),recipe.jobInstability(input),Optional.of(UUID.randomUUID()),cost);
        var ordinary=NativeInfusion.start(recipe,work,input,lookup);
        assertTrue(ordinary.matches(recipe,physical,null));
        work.setEssentia(work.essentia().reduce(air,4));
        var saved=ordinary.save(lookup);
        var loaded=NativeInfusion.load(saved,2,lookup);
        assertNotNull(loaded);
        assertEquals(6,loaded.work.essentia().amountOf(air));
        assertEquals(10,loaded.work.cost().amountOf(air));
        assertTrue(loaded.verifyDefinition(recipe,physical,lookup,null));
        var changed=new InfusionRecipe(recipe.catalyst(),recipe.components(),cost,4,new ItemStack(Items.DIAMOND_SWORD),Optional.empty());
        assertFalse(loaded.verifyDefinition(changed,physical,lookup,null));
        assertNull(NativeInfusion.load(saved,1,lookup));
    }

    @Test void realInfusionEnchantmentAndScaledRunicCalculationsKeepOriginalComponents() {
        // Standalone JVMs do not dispatch NeoForge's RegisterEvent. Bind the two API types for this fixture.
        var types=(MappedRegistry<DataComponentType<?>>)BuiltInRegistries.DATA_COMPONENT_TYPE;
        types.unfreeze();
        try {
            if (!types.containsKey(TTDataComponents.RUNIC_CHARGE.getId()))
                Registry.register(types,TTDataComponents.RUNIC_CHARGE.getId(),
                        DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.INT).build());
            if (!types.containsKey(TTDataComponents.INFUSION_ENCHANTMENTS.getId()))
                Registry.register(types,TTDataComponents.INFUSION_ENCHANTMENTS.getId(),
                        DataComponentType.<InfusionEnchantments>builder().persistent(InfusionEnchantments.CODEC).build());
        } finally { types.freeze(); }
        var parts=List.of(Ingredient.of(Items.DIAMOND));
        var enchant=new InfusionEnchantmentRecipe(InfusionEnchantment.ARCING,parts,AspectList.EMPTY,
                Ingredient.of(Items.IRON_SWORD),Optional.empty());
        var source=new ItemStack(Items.IRON_SWORD);
        source.setDamageValue(35);
        var enchInput=NativeInfusion.input(new HybridRecipe.Input(source,List.of(new ItemStack(Items.DIAMOND)),List.of()));
        assertTrue(enchant.matches(enchInput,null));
        var enchanted=enchant.jobResult(enchInput,RandomSource.create(77),regs);
        assertEquals(1,InfusionEnchantmentHelper.level(enchanted,InfusionEnchantment.ARCING));
        assertEquals(0,InfusionEnchantmentHelper.level(source,InfusionEnchantment.ARCING));
        assertEquals(35,enchanted.getDamageValue());
        var armor=new ItemStack(Items.IRON_CHESTPLATE);
        armor.set(TTDataComponents.RUNIC_CHARGE.get(),12);
        var ingredients=new ArrayList<ItemStack>();
        ingredients.add(new ItemStack(Items.DIAMOND));
        for (int i=0;i<12;i++) ingredients.add(new ItemStack(Items.EMERALD));
        var shielding=new InfusionRunicAugmentRecipe(parts,Ingredient.of(Items.EMERALD),AspectList.EMPTY,
                Ingredient.of(Items.IRON_CHESTPLATE),Optional.empty());
        var input=NativeInfusion.input(new HybridRecipe.Input(armor,ingredients,List.of()));
        assertTrue(shielding.matches(input,null));
        assertEquals(13,shielding.jobComponents(input).size());
        assertEquals(11,shielding.jobInstability(input));
        assertEquals(13,InfusionRunicAugmentRecipe.charge(shielding.jobResult(input,RandomSource.create(18),regs)));
        assertEquals(12,InfusionRunicAugmentRecipe.charge(armor));
        ingredients.remove(12);
        assertFalse(shielding.matches(NativeInfusion.input(new HybridRecipe.Input(armor,ingredients,List.of())),null));
    }
}
