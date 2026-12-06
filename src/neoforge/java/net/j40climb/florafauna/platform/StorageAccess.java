package net.j40climb.florafauna.platform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
public final class StorageAccess {
 //? if >1.21.1 {
 public static ResourceHandler<ItemResource> get(Level level,BlockPos pos,Direction side){return level.getCapability(Capabilities.Item.BLOCK,pos,side);}
 //?} else {
 /*public static net.neoforged.neoforge.items.IItemHandler get(Level level, BlockPos pos, Direction side) {
     return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
 }

 public static ResourceHandler<ItemResource> pod(Level level, BlockPos pos, Direction side) {
     var handler = get(level, pos, side);
     return handler instanceof PodCapability capability ? capability.storage() : null;
 }
 *///?}
}
