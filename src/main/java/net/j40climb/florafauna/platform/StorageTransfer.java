package net.j40climb.florafauna.platform;

import net.minecraft.world.item.ItemStack;
//? if neoforge {
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
//?} else {
/*import net.j40climb.florafauna.platform.transfer.ResourceHandler;
import net.j40climb.florafauna.platform.transfer.item.ItemResource;
import net.j40climb.florafauna.platform.transfer.transaction.Transaction;
*///?}

public final class StorageTransfer {
    private StorageTransfer() {}

    //? if neoforge && <=1.21.1 {
    /*public static int insert(net.neoforged.neoforge.items.IItemHandler handler, ItemStack stack, int amount, boolean simulate) {
        ItemStack offered = stack.copyWithCount(amount);
        ItemStack remainder = net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(handler, offered, simulate);
        return amount - remainder.getCount();
    }
    *///?} else {
    public static int insert(ResourceHandler<ItemResource> handler, ItemStack stack, int amount, boolean simulate) {
        try (Transaction tx = Transaction.openRoot()) {
            int inserted = (int) handler.insert(ItemResource.of(stack), amount, tx);
            if (!simulate && inserted > 0) tx.commit();
            return inserted;
        }
    }
    //?}
}
