package net.j40climb.florafauna.common.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
//? if >1.21.1 {
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
//?}

public final class EntityPersistence {
    private EntityPersistence() {}

    public static CompoundTag save(Entity entity) {
        //? if >1.21.1 {
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
        entity.saveWithoutId(output);
        return output.buildResult();
        //?} else {
        /*return entity.saveWithoutId(new CompoundTag());
        *///?}
    }

    public static void load(Entity entity, CompoundTag data) {
        //? if >1.21.1 {
        entity.load(TagValueInput.create(ProblemReporter.DISCARDING, entity.registryAccess(), data));
        //?} else {
        /*entity.load(data);
        *///?}
    }
}
