package net.j40climb.florafauna.platform.registry;

import java.util.function.Supplier;
import net.neoforged.neoforge.attachment.AttachmentType;

/** Keeps attachment definitions shared while NeoForge owns its native builder. */
public final class AttachmentBuilder {
    private AttachmentBuilder() {}
    //? if >1.21.1 {
    public static <T> AttachmentType.Builder<T> builder(Supplier<T> initializer) {
        return AttachmentType.builder(initializer);
    }
    //?} else {
    /*public static <T> LegacyBuilder<T> builder(Supplier<T> initializer) {
        return new LegacyBuilder<>(AttachmentType.builder(initializer));
    }

    public record LegacyBuilder<T>(AttachmentType.Builder<T> delegate) {
        public LegacyBuilder<T> serialize(com.mojang.serialization.MapCodec<T> codec) {
            delegate.serialize(codec.codec());
            return this;
        }

        public LegacyBuilder<T> sync(net.minecraft.network.codec.StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf, T> codec) {
            delegate.sync(codec);
            return this;
        }

        public LegacyBuilder<T> sync(java.util.function.BiPredicate<net.neoforged.neoforge.attachment.IAttachmentHolder,
                net.minecraft.server.level.ServerPlayer> predicate,
                net.minecraft.network.codec.StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf, T> codec) {
            delegate.sync(predicate, codec);
            return this;
        }

        public LegacyBuilder<T> copyOnDeath() {
            delegate.copyOnDeath();
            return this;
        }

        public AttachmentType<T> build() {
            return delegate.build();
        }
    }
    *///?}
}
