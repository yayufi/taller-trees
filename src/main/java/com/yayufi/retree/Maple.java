package com.yayufi.retree;

import java.util.Arrays;
import net.runelite.api.ModelData;

// The game's maple is a pole under three stacked lampshades. Its own maple
// for player-owned houses has a forked trunk. Give each limb a round bough
// of leaves and put a wide crown on top.
final class Maple
{
    //                                           center     radius top  depth  phase
    private static final Bough CROWN = new Bough( -35,   20, 200, 690, 192, 1);
    private static final Bough SOUTH = new Bough( 135,  125, 170, 580, 190, 1);
    private static final Bough WEST = new Bough( -172,   80, 152, 520, 175, 2.2f);
    private static final Bough NORTH = new Bough( -45, -150, 175, 640, 200, 3.1f);
    private static final Bough EAST = new Bough(  165,  -85, 150, 500, 165, 4.4f);

    private static final int LEAVES = 49;

    private Maple() {}

    static TreeModel[] parts()
    {
        return new TreeModel[]{
            TreeModel.tree(12928, 265, 448, Maple::trunk).textures(33, 214).rebuilt(),
            CROWN.crown(33), SOUTH.leaves(33), WEST.leaves(33), NORTH.leaves(33), EAST.leaves(33)};
    }

    static TreeModel tree()
    {
        TreeModel[] parts = parts();
        return parts[0].withParts(Arrays.copyOfRange(parts, 1, parts.length));
    }

    // Thicker, with a low fork and limbs that reach into the boughs.
    static boolean trunk(ModelData data, int count)
    {
        float[] x = data.getVerticesX();
        float[] y = data.getVerticesY();
        float[] z = data.getVerticesZ();
        if (Growth.height(x, y, z, count) <= 0 || !Canopy.leaves(data, 0, LEAVES, 33))
        {
            return false;
        }
        for (int i = LEAVES; i < count; i++)
        {
            float height = -y[i];
            float limb = Math.max(0, (height - 215) / 148);
            float width = 1.15f + .70f * Growth.smooth(0, 70, height) + .45f * Math.min(1, limb);
            x[i] *= width;
            z[i] *= width;
            y[i] = limb > 0 ? -245 - 235 * limb : y[i] * 245 / 215;
        }
        NORTH.core(x, y, z, 0, 13, .72f);
        SOUTH.core(x, y, z, 13, 12, .72f);
        WEST.core(x, y, z, 25, 12, .72f);
        EAST.core(x, y, z, 37, 12, .72f);
        return true;
    }
}
