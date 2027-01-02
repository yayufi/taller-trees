package com.yayufi.retree;

import net.runelite.api.ModelData;

// A round bough of leaves, or a wide crown, for trees that get a new shape.
// The bough is an ordinary tree's leaves, the crown is an oak's top.
final class Bough implements TreeModel.Shape
{
    // Rows of leaves: first vertex, corners, half turn, then the width and
    // depth of the upper and lower edge. Each row starts just inside the one
    // above, so neither its corners nor the sky show between them.
    private static final float[][] CROWN_ROWS = {
        {74, 5, 0, .02f, 0, .22f, .02f},
        {64, 5, 0, .17f, .015f, .60f, .27f},
        {48, 8, 0, .30f, .14f, .70f, .28f},
        {32, 8, 0, .50f, .23f, .98f, .62f},
        {16, 8, 1, .78f, .50f, 1.02f, 1.02f},
        {0, 8, 0, .86f, .76f, .86f, 1.42f}};
    private static final float[][] BOUGH_ROWS = {
        {25, 6, 1, .74f, .40f, 1.01f, .86f},
        {0, 6, 1, .86f, .70f, .72f, 1.24f}};
    private static final int[] SHOULDER = {12, 15, 23, 21, 19, 17};
    private static final int[] EDGE = {13, 14, 24, 22, 20, 18};

    private final float x, z, radius, top, depth, phase;
    private boolean solid;

    Bough(float x, float z, float radius, float top, float depth, float phase)
    {
        this.x = x;
        this.z = z;
        this.radius = radius;
        this.top = top;
        this.depth = depth;
        this.phase = phase;
    }

    // Leaves without gaps end in a strip of stretched texture unless the two
    // edges of a row are parallel, so only the open hem rises and falls.
    Bough solid()
    {
        solid = true;
        return this;
    }

    TreeModel crown(int texture)
    {
        return TreeModel.tree(33240, 84, 84, this).textures(8, texture);
    }

    TreeModel leaves(int texture)
    {
        return TreeModel.tree(8040, 37, 48, this).textures(8, texture);
    }

    @Override
    public boolean shape(ModelData data, int count)
    {
        float[] x = data.getVerticesX();
        float[] y = data.getVerticesY();
        float[] z = data.getVerticesZ();
        if (Growth.height(x, y, z, count) <= 0 || !Canopy.leaves(data, 0, count, 8))
        {
            return false;
        }
        if (count == 84)
        {
            rows(x, y, z, CROWN_ROWS);
        }
        else
        {
            cap(x, y, z);
            rows(x, y, z, BOUGH_ROWS);
        }
        return true;
    }

    // Leaves of the original tree fill the inside of a bough, out of sight.
    // More pairs of first vertex and count hold the texture on the leaves.
    void core(float[] x, float[] y, float[] z, int first, int count, float size, int... more)
    {
        float left = Float.MAX_VALUE, right = -Float.MAX_VALUE, near = left, far = right, high = left, low = right;
        for (int i = first; i < first + count; i++)
        {
            left = Math.min(left, x[i]);
            right = Math.max(right, x[i]);
            near = Math.min(near, z[i]);
            far = Math.max(far, z[i]);
            high = Math.min(high, y[i]);
            low = Math.max(low, y[i]);
        }
        for (int pair = -2; pair < more.length; pair += 2)
        {
            int from = pair < 0 ? first : more[pair], end = from + (pair < 0 ? count : more[pair + 1]);
            for (int i = from; i < end; i++)
            {
                x[i] = this.x + size * radius * (2 * x[i] - left - right) / Math.max(1, right - left);
                z[i] = this.z + size * radius * (2 * z[i] - near - far) / Math.max(1, far - near);
                y[i] = -top + depth * (.20f + .60f * (y[i] - high) / Math.max(1, low - high));
            }
        }
    }

    private void cap(float[] x, float[] y, float[] z)
    {
        place(x, y, z, 16, 0, 0, 0, 0, 0);
        for (int i = 0; i < 6; i++)
        {
            double angle = i * Math.PI / 3 + Math.PI;
            place(x, y, z, SHOULDER[i], angle, .58f, .12f, .92f, 0);
            place(x, y, z, EDGE[i], angle, .92f, .52f, .92f, .832f);
        }
    }

    private void rows(float[] x, float[] y, float[] z, float[][] rows)
    {
        for (float[] row : rows)
        {
            row(x, y, z, (int) row[0], (int) row[1], (int) row[2], row[3], row[4], row[5], row[6]);
        }
    }

    private void row(float[] x, float[] y, float[] z, int first, int corners, int half,
                     float width, float down, float edgeWidth, float edgeDown)
    {
        for (int i = 0; i < corners; i++)
        {
            double angle = 2 * Math.PI * i / corners + half * Math.PI;
            place(x, y, z, i == 0 ? first : first + 2 * i + 1, angle, width, down, edgeWidth, 0);
            place(x, y, z, i == 0 ? first + 1 : first + 2 * i, angle, edgeWidth, edgeDown, edgeWidth, Math.min(1, 1.6f * edgeDown));
        }
    }

    // Uneven, but the same for every tree.
    private void place(float[] x, float[] y, float[] z, int i, double angle, float width, float down,
                       float edgeWidth, float sway)
    {
        double turn = angle + 1.7 * phase;
        float bend = .17f * Math.min(1, 1.3f * (solid ? edgeWidth : width));
        float reach = radius * width * (1 + bend * Willow.uneven(turn, phase));
        x[i] = this.x + (float) Math.cos(turn) * reach;
        z[i] = this.z + (float) Math.sin(turn) * reach;
        float wave = solid && down < 1 ? 0 : 15 * sway;
        y[i] = -(top - depth * down + wave * Willow.uneven(2 * turn, phase + 3 * down));
    }
}
