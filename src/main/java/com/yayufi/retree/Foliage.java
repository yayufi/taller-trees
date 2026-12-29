package com.yayufi.retree;

import net.runelite.api.ModelData;

// On these trees the canopy is a separate mesh. Keep the native expression,
// limbs and exposed roots by growing just the leaves on the decorative copy.
enum Foliage implements TreeModel.Shape
{
    SPIRIT(42, .32f, .30f),
    PRIF_SPIRIT(444, .23f, .14f),
    MANGROVE(21, .30f, .30f),
    TALL_MANGROVE(22, .30f, .30f);

    private final int leafFaces;
    private final float heightGain;
    private final float widthGain;

    Foliage(int leafFaces, float heightGain, float widthGain)
    {
        this.leafFaces = leafFaces;
        this.heightGain = heightGain;
        this.widthGain = widthGain;
    }

    private boolean isLeaf(short material, short color)
    {
        if (this == SPIRIT)
        {
            return material == 8;
        }
        if (this == PRIF_SPIRIT)
        {
            return material == 12818 || material == 12942 || material == 13964 || material == 14858;
        }
        // The mangrove crowns include hidden triangles sharing the
        // textured vertices. They must move with the rest of the crown.
        return material == 8 || material == 60 || (material == -1 && color == 127);
    }

    @Override
    public boolean shape(ModelData data, int count)
    {
        float[] x = data.getVerticesX();
        float[] y = data.getVerticesY();
        float[] z = data.getVerticesZ();
        float height = Growth.height(x, y, z, count);
        int faces = data.getFaceCount();
        boolean mangrove = this == MANGROVE || this == TALL_MANGROVE;
        short[] colors = data.getFaceColors();
        short[] material = this == PRIF_SPIRIT ? colors : data.getFaceTextures();
        int[] a = data.getFaceIndices1();
        int[] b = data.getFaceIndices2();
        int[] c = data.getFaceIndices3();
        if (height <= 0 || material == null || material.length < faces
            || (mangrove && (colors == null || colors.length < faces)) || a == null || b == null
            || c == null || a.length < faces || b.length < faces || c.length < faces)
        {
            return false;
        }

        // Reject changed meshes before touching any vertices. A triangle
        // joining a leaf to a branch would otherwise become a visible spike.
        byte[] parts = new byte[count];
        int leaves = 0;
        int hidden = 0;
        float rim = height;
        for (int i = 0; i < faces; i++)
        {
            if (a[i] < 0 || a[i] >= count || b[i] < 0 || b[i] >= count || c[i] < 0 || c[i] >= count)
            {
                return false;
            }
            boolean leaf = isLeaf(material[i], mangrove ? colors[i] : 0);
            if (mangrove && leaf)
            {
                // Both tall models have a separate low side branch.
                float bottom = -Math.max(y[a[i]], Math.max(y[b[i]], y[c[i]]));
                leaf = this != TALL_MANGROVE || bottom > .75f * height;
                if (leaf)
                {
                    rim = Math.min(rim, bottom);
                    if (material[i] == -1)
                    {
                        hidden++;
                    }
                }
            }
            byte part = (byte) (leaf ? 1 : 2);
            parts[a[i]] |= part;
            parts[b[i]] |= part;
            parts[c[i]] |= part;
            if (leaf)
            {
                leaves++;
            }
        }
        if (leaves != leafFaces || (mangrove && leaves - hidden != 18))
        {
            return false;
        }
        for (byte part : parts)
        {
            if (part == 3)
            {
                return false;
            }
        }

        for (int i = 0; i < count; i++)
        {
            if (parts[i] != 1)
            {
                // Zero area on our detached copy. No extra face, arms, roots,
                // grass or alpha pass. Never write to the game's index buffers.
                x[i] = z[i] = 0;
                y[i] = -.8f * height;
                continue;
            }
            if (mangrove)
            {
                // Uniform scaling preserves leaf normals. Anchor near the
                // lower edge so the native and added leaves overlap.
                x[i] *= 1 + widthGain;
                z[i] *= 1 + widthGain;
                y[i] += (y[i] + rim) * heightGain - .02f * height;
                continue;
            }
            if (this == SPIRIT)
            {
                // The textured leaves sit over a live face. Keep their relative
                // proportions and move the entire crown clear of the eyes.
                x[i] *= 1 + widthGain;
                z[i] *= 1 + widthGain;
                y[i] = y[i] * (1 + widthGain) - height * (heightGain - widthGain);
                continue;
            }
            float t = -y[i] / height;
            float high = Growth.smooth(.54f, .99f, t);
            float width = 1 + widthGain * (.6f + .4f * high);
            x[i] *= width;
            z[i] *= width;
            // Keep the low leaves away from the eyes, lift the upper boughs.
            y[i] -= height * heightGain * (.13f + .87f * high);
        }
        return true;
    }
}
