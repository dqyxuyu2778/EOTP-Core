package dev.eotp.core.compat.artifice;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
/** Scope an upstream fixed gun profile to the stack currently being processed. Restored even on failure. */
public final class CapacityContext {
 private static final ThreadLocal<ItemStack> CURRENT=new ThreadLocal<>();
 public static <T>T with(ItemStack stack,Supplier<T> action){var old=CURRENT.get();CURRENT.set(stack);try{return action.get();}finally{if(old==null)CURRENT.remove();else CURRENT.set(old);}}
 public static void run(ItemStack stack,Runnable action){with(stack,()->{action.run();return null;});}
 public static int adjust(int base){var stack=CURRENT.get();return stack==null?base:WeaponAccessories.capacity(base,stack);}
}
