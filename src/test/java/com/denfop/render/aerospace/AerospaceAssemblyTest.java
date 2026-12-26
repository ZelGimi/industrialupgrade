package com.denfop.render.aerospace;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.denfop.render.animation.EnergyMatterTimeline;

import org.junit.jupiter.api.Test;

class AerospaceAssemblyTest {

    @Test
    void rigCanTransformItsWristIntoWorldSpaceAndBack() {
        for (String machine : new String[] {"rocket", "satellite", "probe"}) {
            for (var arm : AerospaceRig.arms(machine)) {
                var moved =
                        AerospaceMotion.tip(
                                arm.wrist(),
                                arm.shoulder(),
                                arm.elbow(),
                                arm.axis(),
                                arm.a(),
                                arm.b());
                var restored =
                        AerospaceMotion.inverseTip(
                                moved, arm.shoulder(), arm.elbow(), arm.axis(), arm.a(), arm.b());
                assertArrayEquals(arm.wrist(), restored, 1e-9, arm.key());
                var target = new double[] {.5, 1.2, .5};
                var aim =
                        AerospaceMotion.aim(
                                arm.wrist(),
                                arm.restYaw(),
                                arm.restPitch(),
                                arm.length(),
                                target,
                                1);
                assertEquals(
                        arm.length(),
                        AerospaceMotion.distance(arm.wrist(), aim.muzzle()),
                        1e-9,
                        arm.key());
                assertTrue(
                        AerospaceMotion.distance(aim.muzzle(), target)
                                < AerospaceMotion.distance(arm.wrist(), target),
                        arm.key());
            }
        }
    }

    @Test
    void allAnimationPartsArePackaged() {
        for (String key : AerospaceRig.KEYS) {
            assertNotNull(
                    getClass()
                            .getResource(
                                    "/assets/industrialupgrade/models/block/animation/aerospace/"
                                            + key
                                            + ".json"),
                    key);
        }
    }

    @Test
    void assemblyInterpolatesProgressAndRetainsCompletionAcrossTheNextRecipe() {
        var clock = new EnergyMatterTimeline();
        clock.accept(.2, true, false, true, 50);
        clock.accept(.6, true, false, false, 54);
        assertEquals(.4, clock.progress(56), 1e-9);
        assertEquals(.6, clock.progress(58), 1e-9);

        clock.accept(1, true, true, false, 59);
        clock.accept(.1, true, false, true, 60);
        assertTrue(clock.flash(63));
        assertFalse(clock.flash(66));
        assertEquals(.1, clock.progress(66), 1e-9);
        assertTrue(
                clock.intensity(66) > clock.intensity(85),
                "Stale telemetry lets the motors slow down");
    }
}
