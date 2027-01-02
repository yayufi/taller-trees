package com.yayufi.retree;

import java.util.Arrays;
import net.runelite.api.ModelData;

// The game's ironwood has a fine gnarled trunk, but only three small tufts
// of leaves on it. Keep the trunk and spread a wide, flat crown over it.
final class Ironwood
{
    private static final Bough CROWN = new Bough(5, 10, 205, 665, 150, 2).solid();
    private static final Bough SOUTH = new Bough(132, -119, 155, 560, 125, 1).solid();
    private static final Bough EAST = new Bough(158, 97, 155, 610, 135, 2.6f).solid();
    private static final Bough NORTH = new Bough(-106, 132, 155, 555, 125, 3.5f).solid();
    private static final Bough WEST = new Bough(-145, -62, 155, 595, 130, 5).solid();

    private Ironwood() {}

    static TreeModel[] parts()
    {
        return new TreeModel[]{
            TreeModel.tree(58643, 509, 479, Ironwood::trunk).textures(8, 199, 60, 199).rebuilt(),
            CROWN.crown(198).cap(48, 84, 199), leaves(SOUTH), leaves(EAST), leaves(NORTH), leaves(WEST)};
    }

    // Dark leaves on top of pale ones, like the game's own tufts.
    private static TreeModel leaves(Bough bough)
    {
        return bough.leaves(198).cap(12, 25, 199);
    }

    static TreeModel tree()
    {
        TreeModel[] parts = parts();
        return parts[0].withParts(Arrays.copyOfRange(parts, 1, parts.length));
    }

    static boolean trunk(ModelData data, int count)
    {
        float[] x = data.getVerticesX();
        float[] y = data.getVerticesY();
        float[] z = data.getVerticesZ();
        if (Growth.height(x, y, z, count) <= 0)
        {
            return false;
        }
        SOUTH.core(x, y, z, 0, 13, .72f, 266, 6, 287, 9);
        EAST.core(x, y, z, 240, 13, .72f, 272, 9, 296, 6);
        NORTH.core(x, y, z, 253, 13, .72f, 281, 6, 302, 9);
        SOUTH.core(x, y, z, 210, 12, .72f);
        EAST.core(x, y, z, 223, 12, .72f);
        WEST.core(x, y, z, 198, 12, .72f);
        for (int i = 13; i < count; i++)
        {
            if (i >= 198 && i < 235 && i != 222 || i >= 240 && i < 311)
            {
                continue;
            }
            float limb = Growth.smooth(180, 330, -y[i]);
            float width = 1.45f + .75f * limb;
            x[i] *= width;
            y[i] = y[i] > -185 ? y[i] * 1.2f : -222 - 1.7f * (-y[i] - 185);
            z[i] *= width;
        }
        return true;
    }
}
