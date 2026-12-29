package dev.eotp.core.storage;
import appeng.api.config.FuzzyMode;
import appeng.api.stacks.AEKeyType;
import appeng.api.storage.cells.IBasicCellItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.*;
import java.util.*;
public final class CoreCellItem extends Item implements IBasicCellItem {
    private final int kib;
    private final AEKeyType type;
    private final int totalTypes;
    public CoreCellItem(int kib,AEKeyType type){this(kib,type,type==EUKeyType.INSTANCE?EUKey.VALUES.size():63);}
    public CoreCellItem(int kib,AEKeyType type,int totalTypes){super(new Properties().stacksTo(1));this.kib=kib;this.type=type;this.totalTypes=totalTypes;}
    @Override public AEKeyType getKeyType(){return type;}
    @Override public int getBytes(ItemStack stack){return Math.multiplyExact(kib,1024);}
    @Override public int getBytesPerType(ItemStack stack){return Math.multiplyExact(kib,8);}
    @Override public int getTotalTypes(ItemStack stack){return totalTypes;}
    @Override public double getIdleDrain(){return 0.5+Math.log(kib)/Math.log(4)*0.5;}
    @Override public FuzzyMode getFuzzyMode(ItemStack stack){return FuzzyMode.IGNORE_ALL;}
    @Override public void setFuzzyMode(ItemStack stack,FuzzyMode mode){}
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> text,TooltipFlag flag){addCellInformationToTooltip(stack,text);}
    @Override public Optional<TooltipComponent> getTooltipImage(ItemStack stack){return getCellTooltipImage(stack);}
}
