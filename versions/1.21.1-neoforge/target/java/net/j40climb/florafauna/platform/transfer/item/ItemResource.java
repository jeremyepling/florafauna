package net.j40climb.florafauna.platform.transfer.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** A component-preserving item identity without an associated quantity. */
public final class ItemResource {
    public static final ItemResource EMPTY = new ItemResource(ItemStack.EMPTY);
    private final ItemStack sample;

    private ItemResource(ItemStack sample) {
        this.sample = sample;
    }

    public static ItemResource of(ItemLike item) {
        return of(new ItemStack(item));
    }

    public static ItemResource of(ItemStack stack) {
        return stack.isEmpty() ? EMPTY : new ItemResource(stack.copyWithCount(1));
    }

    public Item getItem() { return sample.getItem(); }
    public int getMaxStackSize() { return sample.getMaxStackSize(); }
    public boolean isEmpty() { return sample.isEmpty(); }
    public boolean matches(ItemStack stack) { return ItemStack.isSameItemSameComponents(sample, stack); }
    public ItemStack toStack() { return sample.copy(); }
    public ItemStack toStack(int count) { return sample.copyWithCount(count); }
}
