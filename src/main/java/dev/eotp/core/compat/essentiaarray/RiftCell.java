package dev.eotp.core.compat.essentiaarray;

import appeng.api.stacks.AEKeyType;
import appeng.items.storage.BasicStorageCell;
import net.minecraft.world.item.Item;

public final class RiftCell extends BasicStorageCell {
    public static final int TYPES = 315;

    public RiftCell(AEKeyType type) {
        super(new Item.Properties().stacksTo(1), 4.0, 256 * 1024, 65536, TYPES, type);
    }
}
