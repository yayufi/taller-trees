package com.yayufi.retree;

import net.runelite.api.ModelData;

// Lengthen the trunk below the lowest frond, then scale the entire
// crown evenly. Keep the foot in place even on off-center trunks.
enum Palm implements TreeModel.Shape
{
    ISLAND(1.20f, .26f, .24f),
    CLASSIC(1.20f, .26f, .42f),
    JUNGLE(1.16f, .18f, .35f),
    FAN(1.20f, .16f, .32f),
    COCONUT(1.25f, .25f, .50f);

    private final float scale;
    private final float lift;
    private final float crownStart;

    Palm(float scale, float lift, float crownStart)
    {
        this.scale = scale;
        this.lift = lift;
        this.crownStart = crownStart;
    }

    @Override
    public boolean shape(ModelData data, int count)
    {
        float[] x = data.getVerticesX(), y = data.getVerticesY(), z = data.getVerticesZ();
        float height = Growth.height(x, y, z, count);
        if (height <= 0)
        {
            return false;
        }
        // All six harvest meshes use the mature tree's origin and height,
        // even when only one coconut is left.
        if (this == COCONUT)
        {
            height = 306;
        }
        // One tropical fan has two open stems ending five units above
        // the origin. Seat just the bottom ring of each stem on the soil.
        float rim = -1;
        if (this == FAN)
        {
            float bottom = y[0];
            for (int i = 1; i < count; i++)
            {
                bottom = Math.max(bottom, y[i]);
            }
            rim = Math.min(rim, bottom);
        }
        for (int i = 0; i < count; i++)
        {
            // The mature coconut palm's open rim alternates between
            // ground level and one unit above it. Seat both on the soil.
            if (y[i] >= rim)
            {
                y[i] = Math.max(0, y[i]);
                continue;
            }
            float t = Math.min(1, -y[i] / (height * crownStart));
            float width = 1 + (scale - 1) * t;
            x[i] *= width;
            z[i] *= width;
            y[i] = y[i] * scale - height * lift * t;
        }
        return true;
    }

    TreeModel wild(int id, int vertices, int faces)
    {
        return TreeModel.tree(id, vertices, faces, this).roots(this == FAN ? TreeRoots.FAN : TreeRoots.PALM);
    }

    static TreeModel coconut(int id, int vertices, int faces)
    {
        return TreeModel.tree(id, vertices, faces, COCONUT);
    }

    static TreeModel deal(int id, int vertices, int faces)
    {
        return coconut(id, vertices, faces).light(0, 0)
            .colors(9110, 10126, 7845, 6808, 21815, 26510, 21696, 26506);
    }
}
