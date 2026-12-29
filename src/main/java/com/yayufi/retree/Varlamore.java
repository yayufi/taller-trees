package com.yayufi.retree;

import net.runelite.api.ModelData;
import net.runelite.api.coords.WorldPoint;

import static com.yayufi.retree.TreeModel.tree;

// Work in the object's original coordinate system. Normalizing each mesh
// by its own height would pull the branches away from their attachment.
enum Varlamore implements TreeModel.Shape
{
    SAVANNAH(1.60f, 1.60f),
    PINE(1.35f, 1.35f),
    GROUND(1, 1),
    REDWOOD(1.25f, 1.55f);

    // The upper object's origin is one level above the root. Only use this
    // cached assembly when the live objects have the same vertical spacing.
    static final int CANOPY_RISE = 240;
    static final int ACACIA_TRUNK = 52425;
    private static final int[] TRUNK_EDGE = {10, 11, 12, 23, 27, 29, 31};
    private static final int[] CANOPY_EDGE = {144, 143, 142, 145, 166, 165, 163};
    private final float width;
    private final float height;

    Varlamore(float width, float height)
    {
        this.width = width;
        this.height = height;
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
            x[i] *= width;
            y[i] *= height;
            z[i] *= width;
        }
        return true;
    }

    static TreeModel acacia()
    {
        int[] bark = {5404, 5537, 5400, 5537, 5524, 5532};
        TreeModel canopy = tree(52429, 394, 377, SAVANNAH).colors(bark).textures(90, 123);
        return tree(ACACIA_TRUNK, 47, 79, SAVANNAH).colors(bark).withParts(canopy).light(50, 750);
    }

    static boolean joinAcacia(ModelData trunk, ModelData canopy)
    {
        // The two open edges coincide before applying the object definitions.
        // Check the correspondence even if the mesh counts still match.
        float[] tx = trunk.getVerticesX(), ty = trunk.getVerticesY(), tz = trunk.getVerticesZ();
        float[] cx = canopy.getVerticesX(), cy = canopy.getVerticesY(), cz = canopy.getVerticesZ();
        for (int i = 0; i < TRUNK_EDGE.length; i++)
        {
            int a = TRUNK_EDGE[i], b = CANOPY_EDGE[i];
            if (ty[a] >= 0 || tx[a] != cx[b] || ty[a] != cy[b] || tz[a] != cz[b])
            {
                return false;
            }
        }
        // Scale the level separation too. Negative Y is up in the model.
        trunk.scale(190, 344, 190);
        canopy.scale(212, 160, 212);
        canopy.translate(0, -Math.round(CANOPY_RISE * SAVANNAH.height), 0);

        // The unequal native scales leave a thin opening. Fit the very end
        // of the trunk to the canopy rim before merging and lighting.
        for (int i = 0; i < TRUNK_EDGE.length; i++)
        {
            int a = TRUNK_EDGE[i], b = CANOPY_EDGE[i];
            tx[a] = cx[b];
            ty[a] = cy[b];
            tz[a] = cz[b];
        }
        return true;
    }

    static TreeModel pine(int variant)
    {
        int[] colors = {
            16685, 16540, 16681, 16536, 16677, 13592, 16673, 10644, 16668, 8722, 16664, 6674,
            3499, 10409, 3619, 10401, 3610, 10392, 7723, 10409, 10915, 10401, 12826, 10392,
            8747, 10537, 11939, 10529
        };
        int height = variant == 2 ? 96 : 112;
        TreeModel foliage = variant == 3 ? tree(42499, 101, 112, PINE) : tree(42501, 126, 144, PINE);
        TreeModel ferns = variant == 2 ? tree(42515, 495, 396, GROUND) : tree(42517, 395, 318, GROUND);
        return tree(42498, 119, 144, PINE).scale(128, height, 128)
            .withParts(foliage.scale(128, height, 128).colors(colors),
                ferns.scale(128, height, 128).colors(colors)).roots(TreeRoots.FERNS);
    }

    static TreeModel redwood(int height)
    {
        return tree(36721, 1887, 2976, REDWOOD).scale(222, height, 222).light(-20, 2500)
            .roots(TreeRoots.REDWOOD);
    }

    // These IDs also appear on Aldarin and in other parts of Varlamore.
    // Test the scenery's position even when looking across an area boundary.
    static boolean savannah(WorldPoint point)
    {
        return point != null && point.getPlane() == 0
            && point.getX() >= 1472 && point.getX() < 1792
            && point.getY() >= 2944 && point.getY() < 3200;
    }

    static boolean auburn(WorldPoint point)
    {
        if (point == null || point.getPlane() != 0)
        {
            return false;
        }
        int x = point.getX();
        int y = point.getY();
        // Valley floor, western trail and the northern redwood grove.
        return (x >= 1344 && x < 1536 && y >= 3264 && y < 3392)
            || (x >= 1248 && x < 1344 && y >= 3312 && y < 3392)
            || (x >= 1312 && x < 1376 && y >= 3392 && y < 3472);
    }
}
