package com.yayufi.retree;

import net.runelite.api.ModelData;

import static com.yayufi.retree.TreeModel.tree;

// The elegant tree in Varrock Castle is two objects, one above the other.
// Enlarge both from the foot of the trunk so they stay joined.
enum Courtyard implements TreeModel.Shape
{
    TRUNK(0),
    CROWN(Varlamore.CANOPY_RISE);

    private static final float SIZE = 1.2f;
    private final int rise;

    Courtyard(int rise)
    {
        this.rise = rise;
    }

    @Override
    public boolean shape(ModelData data, int count)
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
            x[i] *= SIZE;
            y[i] = (y[i] - rise) * SIZE;
            z[i] *= SIZE;
        }
        return true;
    }

    static TreeModel elegant()
    {
        return tree(25862, 279, 409, TRUNK).light(25, 0)
            .colors(6938, 7587, 7062, 7582, 7054, 7706, 4750, 7830, 5002, 7954, 922, 15787)
            .withParts(tree(25861, 378, 642, CROWN)
                .colors(920, 15787, 918, 15783, 916, 15907, 6938, 7830, 7062, 7954, 922, 15787));
    }
}
