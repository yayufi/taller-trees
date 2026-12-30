package com.yayufi.retree;

import java.util.Arrays;
import net.runelite.api.ModelData;

// The game's rosewood carries three small tufts on a stout trunk.
// Stretch the limbs and hang a full crown on them.
final class Rosewood
{
    private static final Bough CROWN = new Bough(5, -5, 180, 680, 205, 4);
    private static final Bough NORTH = new Bough(15, 125, 155, 630, 205, 1.4f);
    private static final Bough EAST = new Bough(120, -115, 155, 555, 195, 2);
    private static final Bough WEST = new Bough(-130, -50, 155, 595, 200, 5.3f);

    private Rosewood() {}

    static TreeModel[] parts()
    {
        return new TreeModel[]{
            TreeModel.tree(58661, 413, 331, Rosewood::trunk).textures(202, 203).rebuilt(),
            CROWN.crown(202).cap(32, 48, 203), leaves(NORTH), leaves(EAST), leaves(WEST)};
    }

    // Its leaves are full of gaps, so use the solid ones above the hem.
    private static TreeModel leaves(Bough bough)
    {
        return bough.leaves(202).cap(12, 37, 203);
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
        for (int i = 0; i < count; i++)
        {
            float width = 1.35f + .55f * Growth.smooth(175, 300, -y[i]);
            x[i] *= width;
            y[i] = y[i] > -175 ? y[i] * 1.35f : -236 - 1.75f * (-y[i] - 175);
            z[i] *= width;
        }
        NORTH.core(x, y, z, 119, 41, .80f);
        EAST.core(x, y, z, 163, 41, .80f);
        WEST.core(x, y, z, 207, 41, .80f);
        return true;
    }
}
