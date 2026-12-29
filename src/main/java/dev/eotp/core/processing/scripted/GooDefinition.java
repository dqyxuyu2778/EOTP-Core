package dev.eotp.core.processing.scripted;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class GooDefinition {
    public final ResourceLocation id;
    int tier = 3, counterReducer = 5;
    TagKey<Item> revivalTag = TagKey.create(Registries.ITEM, ResourceLocation.parse("justdirethings:goo_revive_tier_3"));
    String titleKey;
    private ResourceLocation jeiGroup;
    public ScriptedGooBlock block;
    public Item item;
    public BlockEntityType<ScriptedGooEntity> entityType;
    public RecipeType<ScriptedGooRecipe> recipeType;
    public ScriptedGooRecipe.Serializer serializer;
    private boolean committed;
    public GooDefinition(String id) { this.id = ProcessingRegistry.id(id); jeiGroup = this.id; titleKey = "recipe." + this.id.getNamespace() + "." + this.id.getPath(); }
    private void edit() { ProcessingRegistry.checkOpen(); if (committed) throw new IllegalStateException("Already registered: " + id); }
    public GooDefinition tier(int value) { edit(); if (value < 1 || value > 4) throw new IllegalArgumentException("Native goo tier must be 1..4"); tier = value; return this; }
    public GooDefinition counterReducer(int value) { edit(); if (value < 1) throw new IllegalArgumentException("counterReducer must be positive"); counterReducer = value; return this; }
    public GooDefinition revivalTag(String value) { edit(); revivalTag = TagKey.create(Registries.ITEM, ProcessingRegistry.id(value)); return this; }
    public GooDefinition jeiGroup(String value) { edit(); jeiGroup = ProcessingRegistry.id(value); return this; }
    public ResourceLocation jeiGroup() { return jeiGroup; }
    public GooDefinition titleKey(String value) { edit(); titleKey = value; return this; }
    public void register() { edit(); ProcessingRegistry.add(this); committed = true; }
    public String titleKey() { return titleKey; }
}
