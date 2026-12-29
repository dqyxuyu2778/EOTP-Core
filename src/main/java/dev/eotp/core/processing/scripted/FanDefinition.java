package dev.eotp.core.processing.scripted;

import com.chinaex123.create_more_catalysts.init.FanRecipeType.RecipeTypeEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class FanDefinition {
    public final ResourceLocation id;
    public final RecipeTypeEntry recipes;
    ResourceLocation catalyst, catalystTag, displayBlock, particle = ResourceLocation.parse("minecraft:end_rod");
    int darkColor = 0xAAAAAA, lightColor = 0xFFFFFF, priority = 2500;
    float particleChance = .04f;
    String titleKey;
    private boolean committed;
    public FanDefinition(String id) {
        this.id = ProcessingRegistry.id(id);
        titleKey = "recipe." + this.id.getNamespace() + "." + this.id.getPath();
        recipes = new RecipeTypeEntry(this.id, DeferredHolder.create(Registries.RECIPE_SERIALIZER, this.id), DeferredHolder.create(Registries.RECIPE_TYPE, this.id));
    }
    private void edit() { ProcessingRegistry.checkOpen(); if (committed) throw new IllegalStateException("Already registered: " + id); }
    public FanDefinition catalyst(String block) { edit(); catalyst = ProcessingRegistry.id(block); catalystTag = null; displayBlock = catalyst; return this; }
    public FanDefinition catalystTag(String tag, String jeiBlock) { edit(); catalystTag = ProcessingRegistry.id(tag); catalyst = null; displayBlock = ProcessingRegistry.id(jeiBlock); return this; }
    public FanDefinition colors(int dark, int light) { edit(); if ((dark & 0xFF000000) != 0 || (light & 0xFF000000) != 0) throw new IllegalArgumentException("Use RGB colors 0x000000..0xFFFFFF"); darkColor = dark; lightColor = light; return this; }
    public FanDefinition particle(String id, double chance) { edit(); if (!Double.isFinite(chance) || chance < 0 || chance > 1) throw new IllegalArgumentException("Particle chance must be 0..1"); particle = ProcessingRegistry.id(id); particleChance = (float)chance; return this; }
    public FanDefinition priority(int value) { edit(); priority = value; return this; }
    public FanDefinition titleKey(String value) { edit(); titleKey = value; return this; }
    public void register() { edit(); if (displayBlock == null) throw new IllegalArgumentException("Fan requires catalyst or catalystTag: " + id); ProcessingRegistry.add(this); committed = true; }
    public ResourceLocation displayBlock() { return displayBlock; }
    public String titleKey() { return titleKey; }
}
