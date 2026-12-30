package com.yayufi.retree;

import net.runelite.api.Client;
import net.runelite.api.ModelData;

// A smaller leaf mesh sits behind the cutout texture. Each pair sets
// depth below the tip and radius as fractions of the local crown.
enum CanopyShade
{
    //           shoulder    middle      lower edge
    ROUND(      .27f, .34f, .57f, .51f, .88f, .77f),
    BROAD(      .32f, .56f, .56f, .63f, .70f, .65f),
    OAK_TOP(    .17f, .33f, .52f, .58f, .68f, .64f),
    CAMPHOR(    .20f, .49f, .51f, .61f, .66f, .64f),
    CONIFER(    .25f, .24f, .54f, .42f, .86f, .59f),
    WILLOW(     .20f, .46f, .42f, .60f, .59f, .60f),
    WEEPING(    .16f, .58f, .40f, .78f, .84f, .78f),
    MAGIC(      .29f, .57f, .51f, .67f, .75f, .58f),
    FLAT(       .34f, .46f, .50f, .53f, .60f, .57f),
    MANGROVE(   .43f, .41f, .50f, .44f, .61f, .51f);

    private final float shoulder, upperWidth, middle, middleWidth, edge, lowerWidth;

    CanopyShade(float shoulder, float upperWidth, float middle, float middleWidth,
                float edge, float lowerWidth)
    {
        this.shoulder = shoulder;
        this.upperWidth = upperWidth;
        this.middle = middle;
        this.middleWidth = middleWidth;
        this.edge = edge;
        this.lowerWidth = lowerWidth;
    }

    // One continuous fill would bridge the gaps between yew boughs. Weeping
    // willows fill their added crown instead. Spirit trees already have live leaves underneath.
    static CanopyShade profile(int id)
    {
        switch (id)
        {
            case 1637: return ROUND;
            case 1570: case 1571: return BROAD;
            case 8043: case 33240: return OAK_TOP;
            case 58626: case 8900: return CAMPHOR;
            case 1667: case 1688: case 1611: case 1614: case 3944: return CONIFER;
            case 8131: case 8137: return WILLOW;
            case 7978: case 7987: return MAGIC;
            case 56629: case 56609: case 56607: case 56627: case 56628: return FLAT;
            case 61089: case 61092: return MANGROVE;
            case 58679: case 58680: case 58681: case 58682: return MANGROVE;
            default: return null;
        }
    }

    static ModelData create(Client client, int id, ModelData tree)
    {
        return create(client, id, tree, profile(id));
    }

    static ModelData create(Client client, int id, ModelData tree, CanopyShade shape)
    {
        if (shape == null)
        {
            return null;
        }
        Bounds b = new Bounds();
        if (!b.measure(id, tree, shape))
        {
            return null;
        }
        TreeModel inner = TreeModel.tree(8040, 37, 48, (data, count) -> shape.fit(data, b));
        // Dense native leaves block the skyline but retain detail when seen
        // from below. Match the outer leaves, or the inside shows as gray.
        return inner.textures(8, b.texture).detached(client, Autumn.NONE);
    }

    private int innerTexture(int side)
    {
        switch (side)
        {
            case 8: case 30: return 60;
            case 127: return 128;
            case 90: return 89;
            case 194: return 195;
            case 198: return 199;
            case 202: return 203;
            case 209: return 210;
            case 211: return 212;
            case 33: case 213: return 214;
            default: return -1;
        }
    }

    // Do not bridge the space to a separate lower branch. On the tall
    // mangroves the copied lower branch has already been collapsed.
    private static boolean sideBranch(int id, int vertex)
    {
        switch (id)
        {
            case 1570: return vertex >= 76;
            case 56629: return vertex >= 41 && vertex <= 53;
            case 56609: case 56627: case 56628: return vertex >= 6 && vertex <= 18;
            case 61092: return vertex >= 229;
            case 58679: return vertex < 545 || vertex > 558;
            case 58680: return vertex < 12 || vertex > 25;
            default: return false;
        }
    }

    // Measure after growth, patch scaling and retexturing. Use actual
    // triangles so neither the wood nor the magic tree's stars affect fit.
    private static final class Bounds
    {
        float left = Float.POSITIVE_INFINITY, right = Float.NEGATIVE_INFINITY;
        float near = Float.POSITIVE_INFINITY, far = Float.NEGATIVE_INFINITY;
        float top = Float.POSITIVE_INFINITY, bottom = Float.NEGATIVE_INFINITY;
        float peakX, peakZ;
        int texture = -1;

        boolean measure(int id, ModelData tree, CanopyShade shape)
        {
            short[] textures = tree.getFaceTextures();
            int faces = tree.getFaceCount();
            int[][] corners = {tree.getFaceIndices1(), tree.getFaceIndices2(), tree.getFaceIndices3()};
            if (textures == null || textures.length < faces)
            {
                return false;
            }
            for (int[] indices : corners)
            {
                if (indices == null || indices.length < faces)
                {
                    return false;
                }
            }
            float[] x = tree.getVerticesX(), y = tree.getVerticesY(), z = tree.getVerticesZ();
            for (int i = 0; i < faces; i++)
            {
                int t = textures[i];
                switch (t)
                {
                    case -1: case 34: // Timber or stars
                        continue;
                    case 60: case 89: case 128: case 195: case 199: case 203: case 210: case 212: case 214:
                        break; // Include cap vertices, match the sides after seasonal overrides.
                    default:
                        int dense = shape.innerTexture(t);
                        if (dense < 0 || (texture >= 0 && texture != dense))
                        {
                            return false;
                        }
                        texture = dense;
                }
                for (int[] indices : corners)
                {
                    int v = indices[i];
                    if (v < 0 || v >= tree.getVerticesCount())
                    {
                        return false;
                    }
                    if (sideBranch(id, v))
                    {
                        continue;
                    }
                    if (y[v] < top)
                    {
                        top = y[v];
                        peakX = x[v];
                        peakZ = z[v];
                    }
                    bottom = Math.max(bottom, y[v]);
                    left = Math.min(left, x[v]);
                    right = Math.max(right, x[v]);
                    near = Math.min(near, z[v]);
                    far = Math.max(far, z[v]);
                }
            }
            return texture >= 0 && right - left > 32 && far - near > 32 && bottom - top > 48;
        }
    }

    private boolean fit(ModelData data, Bounds b)
    {
        if (data.getVerticesCount() != 37 || data.getFaceCount() != 48
            || !Canopy.leaves(data, 0, 37, 8))
        {
            return false;
        }
        short[] textures = data.getFaceTextures(), colors = data.getFaceColors();
        byte[] alpha = data.getFaceTransparencies();
        if (colors == null || colors.length < 48 || (alpha != null && alpha.length < 48))
        {
            return false;
        }
        for (int i = 0; i < 48; i++)
        {
            if (textures[i] != 8 || colors[i] != 127 || (alpha != null && alpha[i] != 0))
            {
                return false;
            }
        }

        // Model 8040 has three overlapping skirts with six vertices per
        // rim and one peak. Keep its topology, irregular edges and slope.
        float[] x = data.getVerticesX(), y = data.getVerticesY(), z = data.getVerticesZ();
        float height = b.bottom - b.top;
        for (int i = 0; i < 37; i++)
        {
            float h = -y[i];
            if (i == 16)
            {
                if (h != 464)
                {
                    return false;
                }
                x[i] = b.peakX;
                z[i] = b.peakZ;
                y[i] = b.top + Math.max(3, height * .015f);
                continue;
            }

            float cx, cz, radius, level, depth, width;
            if (i < 12)
            {
                boolean high = h > 250;
                cx = high ? 17 : 14;
                cz = -3;
                radius = high ? 105 : 150;
                level = high ? 298 : 171;
                depth = high ? middle : edge;
                width = high ? middleWidth * .90f : lowerWidth;
            }
            else
            {
                boolean cap = i < 25;
                boolean high = h > (cap ? 350 : 300);
                cx = high ? 20 : 0;
                cz = high ? -4 : 0;
                radius = high ? 140 : 195;
                if (cap)
                {
                    level = high ? 406 : 281;
                    depth = high ? shoulder : middle;
                    width = high ? upperWidth : middleWidth;
                }
                else
                {
                    level = high ? 342 : 216;
                    depth = high ? (shoulder + middle) / 2 : (middle + edge) / 2;
                    width = high ? upperWidth * .9f : (middleWidth + lowerWidth) / 2;
                }
            }
            if (!Float.isFinite(h) || !Float.isFinite(x[i]) || !Float.isFinite(z[i])
                || Math.abs(h - level) > 30 || Math.abs(x[i] - cx) > 1.1f * radius || Math.abs(z[i] - cz) > radius)
            {
                return false;
            }
            float lean = Math.max(0, 1 - depth * 2);
            x[i] = shift(b.left, b.right, b.peakX, lean, (x[i] - cx) * width / radius);
            z[i] = shift(b.near, b.far, b.peakZ, lean, (z[i] - cz) * width / radius);
            y[i] = b.top + height * (depth - (h - level) * .0006f);
        }
        return true;
    }

    private static float shift(float min, float max, float tip, float lean, float offset)
    {
        float center = (min + max) * .5f;
        return center + lean * (tip - center) + offset * (max - min) * .5f;
    }
}
