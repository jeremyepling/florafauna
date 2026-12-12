package net.j40climb.florafauna.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.JUnitLikeTestReporter;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;

import net.minecraft.world.phys.Vec3;

import java.io.File;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import javax.xml.parsers.ParserConfigurationException;

public final class LegacyGameTests {
    @GameTestGenerator
    public Collection<TestFunction> tests() {
        var report = System.getProperty("florafauna.legacyGameTestReport");
        if (report != null) {
            try {
                GlobalTestReporter.replaceWith(new JUnitLikeTestReporter(new File(report)));
            } catch (ParserConfigurationException error) {
                throw new IllegalStateException("Could not initialize the GameTest XML reporter", error);
            }
        }
        var functions = new ArrayList<TestFunction>();
        // Match on the ID path separately because a namespace colon is not a valid Windows path.
        var parts = System.getProperty("florafauna.gametest.filter", "florafauna:*").split(":", 2);
        var namespace = FileSystems.getDefault().getPathMatcher("glob:" + parts[0]);
        var path = FileSystems.getDefault().getPathMatcher("glob:" + parts[1]);
        FloraFaunaGameTests.registerCases((name, structure, timeout, setupTicks, test) -> {
            if (!namespace.matches(Path.of("florafauna")) || !path.matches(Path.of(name))) return;
            var template = structure.equals(ResourceLocation.withDefaultNamespace("empty"))
                    ? ResourceLocation.fromNamespaceAndPath("florafauna", "empty") : structure;
            functions.add(new TestFunction("florafauna", "florafauna:" + name, template.toString(), timeout, setupTicks, true,
                    template.getPath().startsWith("plots/") ? helper -> test.accept(new PlotHelper(helper)) : test));
        });
        return functions;
    }

    /** Saved plots use template-local coordinates. In 1.21.1 the test block sits one below the template. */
    private static final class PlotHelper extends GameTestHelper {
        PlotHelper(GameTestHelper helper) {
            super(helper.testInfo);
        }

        @Override
        public BlockPos absolutePos(BlockPos pos) {
            return super.absolutePos(pos.above());
        }

        @Override
        public BlockPos relativePos(BlockPos pos) {
            return super.relativePos(pos).below();
        }

        @Override
        public Vec3 absoluteVec(Vec3 position) {
            return super.absoluteVec(position.add(0, 1, 0));
        }

        @Override
        public Vec3 relativeVec(Vec3 position) {
            return super.relativeVec(position).subtract(0, 1, 0);
        }
    }
}
