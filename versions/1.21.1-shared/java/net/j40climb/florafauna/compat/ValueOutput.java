package net.j40climb.florafauna.compat;

import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/** Writes the same field names and codecs as the shared block entity implementation. */
public record ValueOutput(CompoundTag tag, HolderLookup.Provider registries) {
    public <T> void store(String key, Codec<T> codec, T value) {
        tag.put(key, codec.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), value).getOrThrow());
    }

    public void putInt(String key, int value) {
        tag.putInt(key, value);
    }

    public void putLong(String key, long value) {
        tag.putLong(key, value);
    }

    public void putDouble(String key, double value) {
        tag.putDouble(key, value);
    }
}
