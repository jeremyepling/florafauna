package net.j40climb.florafauna.common.util;

import com.mojang.serialization.Codec;
import net.j40climb.florafauna.FloraFauna;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
//? if >1.21.1 {
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedDataType;
//?} else {
/*import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import java.util.function.Function;
*///?}

import java.util.function.Supplier;

/** One codec and one server-level owner across the two vanilla storage APIs. */
public abstract class LevelSavedData extends SavedData {
    public interface Type<T> {
        T get(ServerLevel level);
    }

    //? if 1.21.1 {
    /*private Function<HolderLookup.Provider, CompoundTag> encoder;

    @Override
    public final CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        return encoder.apply(registries);
    }
    *///?}

    public static <T extends LevelSavedData> Type<T> createType(String name, Supplier<T> factory, Codec<T> codec) {
        //? if >1.21.1 {
        var type = new SavedDataType<>(Identifier.fromNamespaceAndPath(FloraFauna.MOD_ID, name),
                factory, codec, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
        return level -> level.getDataStorage().computeIfAbsent(type);
        //?} else {
        /*var type = new SavedData.Factory<>(factory, (tag, registries) ->
                codec.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag).getOrThrow(),
                DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
        return level -> {
            T data = level.getDataStorage().computeIfAbsent(type, FloraFauna.MOD_ID + "_" + name);
            LevelSavedData base = data;
            if (base.encoder == null) {
                base.encoder = registries -> (CompoundTag) codec.encodeStart(
                        registries.createSerializationContext(NbtOps.INSTANCE), data).getOrThrow();
            }
            return data;
        };
        *///?}
    }
}
