package dev.dryaides.minuit.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EntityPoseTest {

    /** The showcase's preview box, in gui pixels. */
    private static final int W = 80, H = 120;

    /** The eight corners of a box standing on y = 0, centred on (x, z). */
    private static ModelBounds box(float x, float z, float width, float height, float depth) {
        ModelBounds b = new ModelBounds();
        for (int i = 0; i < 8; i++) {
            b.add(x + ((i & 1) == 0 ? -width : width) / 2F, (i & 2) == 0 ? 0F : height,
                    z + ((i & 4) == 0 ? -depth : depth) / 2F);
        }
        return b;
    }

    @Test
    void aTallBoxFitsItsHeightAtTheWorstTilt() {
        // 1 x 2 x 1 block: radius sqrt(0.5) ~ 0.707, half height 1. Tilted 30 degrees it shows
        // cos 30 + 0.707 sin 30 ~ 1.220 blocks above and below its middle: 108 px / 2.440 ~ 44.26 px a block,
        // under the width's 72 px / 1.414 ~ 50.9.
        EntityPose pose = EntityPose.of(0, 0, W, H, box(0F, 0F, 1F, 2F, 1F), 0F, 0F);
        assertEquals(44.26F, pose.size(), 0.05F);
    }

    @Test
    void aWideBoxFillsTheWidthWithItsDiagonal() {
        // 3 x 0.5 x 0.5 block: turned onto its diagonal, sqrt(3 * 3 + 0.5 * 0.5) ~ 3.041 blocks span 90% of 80 px.
        EntityPose pose = EntityPose.of(0, 0, W, H, box(0F, 0F, 3F, 0.5F, 0.5F), 0F, 0F);
        assertEquals(72F, pose.size() * (float) Math.sqrt(9.25), 0.05F);
    }

    @Test
    void turningKeepsTheSize() {
        ModelBounds model = box(0F, 0F, 1.5F, 0.9F, 0.9F);
        float size = EntityPose.of(0, 0, W, H, model, 0F, 0F).size();
        assertEquals(size, EntityPose.of(0, 0, W, H, model, 0F, -30F).size(), 1e-4F);
        assertEquals(size, EntityPose.of(0, 0, W, H, model, 90F, 30F).size(), 1e-4F);
        assertEquals(size, EntityPose.of(0, 0, W, H, model, 210F, 30F).size(), 1e-4F);
    }

    @Test
    void anOffsetModelTurnsAboutItsOwnMiddle() {
        EntityPose centred = EntityPose.of(0, 0, W, H, box(0F, 0F, 1F, 2F, 1F), 0F, 0F);
        EntityPose offset = EntityPose.of(0, 0, W, H, box(5F, -3F, 1F, 2F, 1F), 0F, 0F);
        assertEquals(centred.size(), offset.size(), 1e-4F);
        assertEquals(5F, offset.pivotX(), 1e-4F);
        assertEquals(1F, offset.pivotY(), 1e-4F);
        assertEquals(-3F, offset.pivotZ(), 1e-4F);
    }

    @Test
    void aPigSeenFromTheSideStaysInsideItsBox() {
        // Vanilla pig: hitbox 0.9 x 0.9 blocks; body 16 px plus head 8 px = 1.5 blocks from snout to tail.
        EntityPose pig = EntityPose.ofHitbox(0, 0, W, H, 0.9F, 0.9F, 0F);
        assertTrue(pig.size() * 1.5F <= W, "pig length " + pig.size() * 1.5F + " px in a " + W + " px box");
    }

    @Test
    void aPlayerKeepsTheHeightFit() {
        // Vanilla player: hitbox 0.6 x 1.8 blocks; 80% of the box over the height plus a quarter block of head room.
        EntityPose player = EntityPose.ofHitbox(0, 0, W, H, 0.6F, 1.8F, 0F);
        assertEquals(H * 0.8F / 2.05F, player.size(), 0.001F);
    }
}
