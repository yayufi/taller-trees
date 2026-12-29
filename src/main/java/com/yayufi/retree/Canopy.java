package com.yayufi.retree;

import net.runelite.api.ModelData;

// Applied once to a detached, already sized mesh. Each range is a native
// strip of leaves or a branch's crown. Do not stretch the wood between them.
final class Canopy
{
    private Canopy()
    {
    }

    // Check the material of every face touching the range. Some trees use
    // the same vertex for an untextured limb and a leaf. Leave those alone.
    static boolean leaves(ModelData data, int first, int count, int texture)
    {
        int faces = data.getFaceCount();
        int vertices = data.getVerticesCount();
        short[] materials = data.getFaceTextures();
        int[] a = data.getFaceIndices1();
        int[] b = data.getFaceIndices2();
        int[] c = data.getFaceIndices3();
        if (first < 0 || count <= 0 || first > vertices - count || faces <= 0
            || materials == null || materials.length < faces || a == null || b == null || c == null
            || a.length < faces || b.length < faces || c.length < faces)
        {
            return false;
        }

        boolean[] seen = new boolean[count];
        int[][] indices = {a, b, c};
        int remaining = count;
        for (int i = 0; i < faces; i++)
        {
            for (int[] corner : indices)
            {
                if (corner[i] < 0 || corner[i] >= vertices)
                {
                    return false;
                }
                int local = corner[i] - first;
                if (local < 0 || local >= count)
                {
                    continue;
                }
                if (materials[i] != texture && !(texture == 8 && materials[i] == 60))
                {
                    return false;
                }
                if (!seen[local])
                {
                    seen[local] = true;
                    remaining--;
                }
            }
        }
        return remaining == 0;
    }

    // Separate crowns grow around their own centers. Move each crown as a
    // whole when limiting its height so the peak never flattens.
    private static void cluster(ModelData data, int first, int count, float scale,
                                float spacing, float lift, boolean fixPeak)
    {
        float[] x = data.getVerticesX();
        float[] y = data.getVerticesY();
        float[] z = data.getVerticesZ();
        float cx = 0, cy = 0, cz = 0;
        float peak = y[first];
        for (int i = first; i < first + count; i++)
        {
            cx += x[i];
            cy += y[i];
            cz += z[i];
            peak = Math.min(peak, y[i]);
        }
        cx /= count;
        cy /= count;
        cz /= count;
        float offset = cy * (1 - scale) - lift;
        if (fixPeak)
        {
            offset = peak * (1 - scale);
        }
        for (int i = first; i < first + count; i++)
        {
            x[i] = (x[i] - cx) * scale + cx * spacing;
            z[i] = (z[i] - cz) * scale + cz * spacing;
            y[i] = y[i] * scale + offset;
        }
    }

    static void yew(ModelData data, int first, float lift)
    {
        // Each of the seven boughs is independent. Keep them full but
        // scale the caps and skirts together, including the planted yew.
        if (!leaves(data, first, 71, 8))
        {
            return;
        }
        for (int i = 0; i < 3; i++)
        {
            cluster(data, first + 11 * i, 11, 1.18f, .90f, lift, false);
            cluster(data, first + 33 + 9 * i, 9, 1.18f, .86f, .1f * lift, false);
        }
        cluster(data, first + 60, 11, 1.16f, 1, 0, true);
    }

    static void fill(int id, ModelData data)
    {
        // The gaps between draped willow crowns expose the forked limbs.
        // Leave those meshes at their uniform scale, including the rear bough.
        if (id == 8157)
        {
            yew(data, 61, 16);
        }
    }

    // Magic trees have two shells. Use the game's tiled leaf top on the
    // upper part of the inner shell. Keep the hanging tips and stars intact.
    static void magic(ModelData data)
    {
        if (!leaves(data, 25, 25, 8))
        {
            return;
        }
        short[] textures = data.getFaceTextures();
        int[] a = data.getFaceIndices1();
        int[] b = data.getFaceIndices2();
        int[] c = data.getFaceIndices3();
        float[] y = data.getVerticesY();
        float rim = (y[37] + y[38]) * .5f;
        for (int i = 0; i < data.getFaceCount(); i++)
        {
            if (textures[i] == 8 && a[i] >= 25 && a[i] < 50 && b[i] >= 25 && b[i] < 50
                && c[i] >= 25 && c[i] < 50 && y[a[i]] < rim && y[b[i]] < rim && y[c[i]] < rim)
            {
                textures[i] = 60;
            }
        }
    }
}
