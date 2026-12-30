package com.yayufi.retree;

import net.runelite.api.ModelData;

// Each profile reshapes a single full-height copy. A wide foot surrounds the
// original roots, a tapered trunk supports the crown, and most growth happens
// above the low branches. The native tree and its clickbox never move.
enum Growth implements TreeModel.Shape
{
    //             height gain, roots, lower trunk, canopy, start of crown
    CLASSIC(      .68f, 1.40f, 1.88f, 1.47f, .25f),
    MAPLE(        .70f, 1.40f, 1.88f, 1.50f, .40f),
    ROUND_WILLOW( .54f, 1.28f, 1.60f, 1.40f, .36f),
    DRAPED(       .30f),
    FORKED(       .50f, 1.21f, 1.42f, 1.35f, .30f),
    MAGIC(        .32f, 1.24f, 1.46f, 1.40f, .42f),
    EVERGREEN(    .39f),
    TALL_EVERGREEN(.18f),
    COMPACT(      .15f),
    PINE(         .39f, 1.23f, 1.31f, 1.18f, .24f),
    TALL_PINE(    .18f, 1.18f, 1.23f, 1.12f, .24f),
    BROAD(        .43f, 1.20f, 1.40f, 1.28f, .48f),
    MATURE(       .15f, 1.12f, 1.19f, 1.12f, .38f),
    SPARSE(       .53f, 1.23f, 1.42f, 1.29f, .34f),
    SLENDER(      .23f, 1.16f, 1.26f, 1.20f, .35f),
    FLAT(         .36f, 1.09f, 1.26f, 1.28f, .48f),
    DARK(         .20f, 1.10f, 1.18f, 1.16f, .40f),
    HOLLOW(       .22f, 1.12f, 1.16f, 1.18f, .40f);

    final float extraHeight;
    private final float roots;
    private final float trunk;
    private final float canopy;
    private final float crownStart;

    // Low branches or snow reach the foot of these trees. Scale the whole mesh.
    Growth(float gain)
    {
        this(gain, 1 + gain, 1 + gain, 1 + gain, .25f);
    }

    Growth(float extraHeight, float roots, float trunk, float canopy, float crownStart)
    {
        this.extraHeight = extraHeight;
        this.roots = roots;
        this.trunk = trunk;
        this.canopy = canopy;
        this.crownStart = crownStart;
    }

    static float smooth(float from, float to, float t)
    {
        float u = Math.min(1, Math.max(0, (t - from) / (to - from)));
        return u * u * (3 - 2 * u);
    }

    static float height(float[] x, float[] y, float[] z, int count)
    {
        if (x == null || y == null || z == null || count > x.length || count > y.length || count > z.length)
        {
            return 0;
        }
        float height = 0;
        for (int i = 0; i < count; i++)
        {
            if (!Float.isFinite(x[i]) || !Float.isFinite(y[i]) || !Float.isFinite(z[i]))
            {
                return 0;
            }
            height = Math.max(height, -y[i]);
        }
        return height;
    }

    @Override
    public boolean shape(ModelData data, int count)
    {
        return shape(data.getVerticesX(), data.getVerticesY(), data.getVerticesZ(), count);
    }

    boolean shape(float[] x, float[] y, float[] z, int count)
    {
        return shape(x, y, z, count, height(x, y, z, count));
    }

    // Snow is a separate mesh. Lift it by the same curve as the tree below,
    // which has its own height, so it keeps lying on the leaves.
    TreeModel.Shape snow(int treeHeight)
    {
        return (data, count) ->
        {
            float[] x = data.getVerticesX();
            float[] y = data.getVerticesY();
            float[] z = data.getVerticesZ();
            if (height(x, y, z, count) <= 0 || !shape(x, y, z, count, treeHeight))
            {
                return false;
            }
            // A little thicker, so no leaf pokes through.
            for (int i = 0; i < count; i++)
            {
                x[i] *= 1.04f;
                y[i] *= 1.02f;
                z[i] *= 1.04f;
            }
            return true;
        };
    }

    private boolean shape(float[] x, float[] y, float[] z, int count, float height)
    {
        if (height <= 0)
        {
            return false;
        }

        // Solid models keep their original growth curve. For textured crowns,
        // finish the trunk adjustment below the lowest leaves, then apply
        // one XYZ scale and a common lift to branches, leaves and effects.
        boolean solid = this == PINE || this == TALL_PINE || this == BROAD || this == MATURE
            || this == SPARSE || this == SLENDER || this == HOLLOW;
        float uniform = (canopy - 1) / extraHeight;
        for (int i = 0; i < count; i++)
        {
            float t = Math.max(0, -y[i] / height);
            float blend = smooth(.11f, crownStart, t);
            float radius = roots + (trunk - roots) * smooth(0, .11f, t);
            radius += (canopy - trunk) * blend;
            float rise = solid ? .20f * t + .80f * smooth(crownStart, 1, t)
                : uniform * t + (1 - uniform) * blend;
            x[i] *= radius;
            z[i] *= radius;
            y[i] -= height * extraHeight * rise;
        }
        return true;
    }
}
