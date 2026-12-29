package dev.eotp.core.dimension.fauna;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;

abstract class PortAnimal extends Animal {
    protected PortAnimal(EntityType<? extends Animal> type,Level level){super(type,level);}
    @Override public boolean removeWhenFarAway(double distance){return !hasCustomName();}
}
