package com.yayufi.retree;

import java.util.Arrays;
import net.runelite.api.ModelData;

// The game's weeping willow is a short pole under three or four separate
// lampshades. Drape the same boughs from a full crown instead. The crown is
// the farmed willow's, and its trunk becomes a second limb.
enum Willow implements TreeModel.Shape
{
    // Each bough: first vertex, count, center, radius, top, curtain, phase
    LEANING(-30, new float[][]{
        {65, 19, 150, -45, 160, 735, 330, 1},
        {84, 13, -70, -150, 155, 660, 300, 2},
        {97, 13, -165, 60, 150, 700, 350, 3},
        {110, 13, 55, 155, 150, 680, 290, 4}}),
    FORKED(20, new float[][]{
        {0, 19, -160, 50, 165, 700, 360, 1},
        {108, 19, 130, 120, 165, 745, 320, 2},
        {130, 19, 50, -160, 160, 660, 320, 3}}),
    LEANING_CROWN(-10, 800, 1, 4, 60, 130),
    FORKED_CROWN(-5, 790, 2.4f, -20, 30, -140);

    private static final int LEAVES = 30;
    private static final float CROWN = 235;
    private static final float DEPTH = .88f * CROWN;
    // The curtains keep the length of their texture and only rise and fall.
    private static final float WAVE = 24;

    private final float[][] boughs;
    private final float footZ;
    private final float x, top, phase, limbX, limbZ;

    Willow(float footZ, float[][] boughs)
    {
        this(boughs, 0, 0, 0, footZ, 0, 0);
    }

    Willow(float x, float top, float phase, float footZ, float limbX, float limbZ)
    {
        this(null, x, top, phase, footZ, limbX, limbZ);
    }

    Willow(float[][] boughs, float x, float top, float phase, float footZ, float limbX, float limbZ)
    {
        this.boughs = boughs;
        this.x = x;
        this.top = top;
        this.phase = phase;
        this.footZ = footZ;
        this.limbX = limbX;
        this.limbZ = limbZ;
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
        if (boughs == null)
        {
            if (!Canopy.leaves(data, 103, 103, LEAVES))
            {
                return false;
            }
            limb(x, y, z);
            crown(x, y, z);
            return true;
        }
        for (float[] bough : boughs)
        {
            if (!Canopy.leaves(data, (int) bough[0], (int) bough[1], LEAVES))
            {
                return false;
            }
        }
        boolean[] leaves = new boolean[count];
        for (float[] bough : boughs)
        {
            int first = (int) bough[0];
            Arrays.fill(leaves, first, first + (int) bough[1], true);
            drape(x, y, z, bough);
        }
        trunk(x, y, z, leaves);
        return true;
    }

    // Uneven, but the same for every tree of a kind.
    static float uneven(double angle, float phase)
    {
        return (float) (.5 * Math.sin(3 * angle + phase) + .3 * Math.sin(5 * angle + 2.1 * phase)
            + .2 * Math.sin(2 * angle + .7 * phase));
    }

    // Twice as thick and tall, and a little more upright.
    private void trunk(float[] x, float[] y, float[] z, boolean[] leaves)
    {
        for (int i = 0; i < leaves.length; i++)
        {
            if (leaves[i])
            {
                continue;
            }
            float t = Math.max(0, -y[i] / 290);
            x[i] = -60 + (x[i] + 60 - 95 * t) * 2 + 155 * t;
            z[i] = footZ / 2 + (z[i] - footZ) * 2;
            y[i] *= 2.1f;
        }
    }

    // A limb from inside the trunk to the other side of the crown.
    private void limb(float[] x, float[] y, float[] z)
    {
        for (int i = 0; i < 103; i++)
        {
            float t = Math.max(0, -y[i] / 382);
            float girth = .28f + .72f * Growth.smooth(.04f, .16f, t);
            x[i] = -70 + (limbX + 70) * t + x[i] * girth;
            z[i] = footZ + (limbZ - footZ) * t + z[i] * girth;
            y[i] = -215 - 370 * t;
        }
    }

    // Apex, inner ring, shoulder and hem. The side facing away from the
    // trunk hangs lower, so the bough flows out of the crown.
    private static void drape(float[] x, float[] y, float[] z, float[] bough)
    {
        int first = (int) bough[0], count = (int) bough[1];
        float radius = bough[4], top = bough[5], length = bough[6];
        boolean fine = count == 19;
        float peak = 0, hem = Float.POSITIVE_INFINITY;
        for (int i = first; i < first + count; i++)
        {
            peak = Math.max(peak, -y[i]);
            hem = Math.min(hem, -y[i]);
        }
        float cx = 0, cz = 0;
        int corners = 0;
        for (int i = first; i < first + count; i++)
        {
            if (-y[i] < hem + 20)
            {
                cx += x[i];
                cz += z[i];
                corners++;
            }
        }
        cx /= corners;
        cz /= corners;
        double out = Math.atan2(bough[3], bough[2]);
        float outX = (float) Math.cos(out), outZ = (float) Math.sin(out);
        for (int i = first; i < first + count; i++)
        {
            float height = -y[i];
            double angle = Math.atan2(z[i] - cz, x[i] - cx);
            float dirX = (float) Math.cos(angle), dirZ = (float) Math.sin(angle);
            float outward = dirX * outX + dirZ * outZ;
            // Fall away from the trunk like one slanted sheet. The curtain
            // keeps its length on the way, or its texture would repeat.
            float level = top - (.60f + .42f * outward) * radius + 28 * uneven(angle, bough[7]);
            float width, inward = 0;
            if (height > peak - 3)
            {
                width = 0;
                inward = .35f;
                level = top;
            }
            else if (height < hem + 20)
            {
                width = 1.05f;
                level -= length;
            }
            else if (fine && height > peak - 20)
            {
                width = .60f;
                inward = .20f;
                level = top - (.17f + .22f * outward) * radius;
            }
            else
            {
                width = fine ? .96f : .92f;
            }
            x[i] = bough[2] + (dirX * width - outX * inward) * radius;
            z[i] = bough[3] + (dirZ * width - outZ * inward) * radius;
            y[i] = -level;
        }
    }

    // A cap, its outer ring and three curtains, each below the last.
    private void crown(float[] x, float[] y, float[] z)
    {
        for (int i = 103; i < 206; i++)
        {
            float height = -y[i];
            double angle = Math.atan2(z[i], x[i]);
            float width, depth, turn = phase, sway = WAVE;
            if (i == 188)
            {
                width = depth = sway = 0;
            }
            else if (i > 188 && i < 199 || (i < 132 || i > 198) && height > 478)
            {
                width = i > 188 && i < 199 ? .44f : .40f;
                depth = .1f;
                sway *= .3f;
            }
            else if (i < 132 || i > 198)
            {
                boolean middle = height > 440;
                width = middle ? .74f : .99f;
                depth = middle ? .31f : .70f;
                sway *= middle ? .5f : 1;
            }
            else if (i < 152)
            {
                boolean hem = height < 400;
                width = hem ? 1.05f : .88f;
                depth = .50f + (hem ? 190 / DEPTH : 0);
            }
            else if (i < 172)
            {
                boolean hem = height < 300;
                width = hem ? 1 : .96f;
                depth = .78f + (hem ? 235 / DEPTH : 0);
                turn += 2;
            }
            else
            {
                width = .74f;
                depth = .95f + (height < 200 ? 170 / DEPTH : 0);
                turn += 4;
            }
            width *= CROWN * (1 + (width > .6f ? .18f : .09f) * uneven(angle, phase));
            x[i] = this.x + (float) Math.cos(angle) * width;
            z[i] = (float) Math.sin(angle) * width;
            y[i] = -(top - depth * DEPTH + sway * uneven(2 * angle, turn));
        }
    }
}
