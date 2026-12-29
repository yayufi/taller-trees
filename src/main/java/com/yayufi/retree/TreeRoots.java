package com.yayufi.retree;

import net.runelite.api.Constants;
import net.runelite.api.GameObject;
import net.runelite.api.ModelData;
import net.runelite.api.Perspective;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

// The bases are open and some redwood edges span more than a tile.
// Fit the enlarged footprint before lighting, with enough overlap for an
// edge to cross a dip between its endpoints on the triangulated ground.
enum TreeRoots
{
    REDWOOD(64, 384),
    MAGIC(56, 160),
    TROPICAL(40, 168),
    FAN(12, 80),
    PALM(16, 128),
    FERNS(32, 288),
    NATIVE(0, 0);

    private static final int TILE = Perspective.LOCAL_TILE_SIZE;
    private static final float OVERLAP = 24;
    // The game bends this share of an ordinary tree over the slope below it.
    private static final float BEND = 80 / 256f;
    private static final float LEVEL = 4;
    private final int foot;
    private final int trunk;

    TreeRoots(int foot, int trunk)
    {
        this.foot = foot;
        this.trunk = trunk;
    }

    // Trees on level ground can share one model. The others always fit their
    // own roots, which have wide bases or need to sink below the soil.
    boolean needsOwnModel(GameObject tree, int turn, ModelData mesh)
    {
        return (this != NATIVE && this != FERNS) || follow(tree, turn, mesh, false) > LEVEL;
    }

    boolean fit(GameObject tree, int turn, ModelData copy)
    {
        return Float.isFinite(follow(tree, turn, copy, true));
    }

    // Returns the largest move of any vertex, or NaN if the ground isn't loaded.
    private float follow(GameObject tree, int turn, ModelData copy, boolean apply)
    {
        WorldView view = tree.getWorldView();
        int[][][] heights = view.getScene().getTileHeights();
        if (heights == null)
        {
            heights = view.getTileHeights();
        }
        int plane = tree.getPlane();
        if (heights == null || plane < 0 || plane >= heights.length || heights[plane] == null)
        {
            return Float.NaN;
        }
        int[][] ground = heights[plane];
        // The scene's extended height grid includes the outer border even
        // for trees inside the normal scene. WorldView's grid starts at 0.
        int offset = ground.length >= Constants.EXTENDED_SCENE_SIZE ? TreeRange.OFFSET : 0;
        LocalPoint center = tree.getLocalLocation();
        int base = tree.getZ();
        boolean diagonal = (tree.getOrientation() & 256) != 0;
        float[] x = copy.getVerticesX();
        float[] y = copy.getVerticesY();
        float[] z = copy.getVerticesZ();
        int count = copy.getVerticesCount();
        float reach = this == NATIVE ? BEND * Growth.height(x, y, z, count) : trunk;
        float most = 0;
        for (int i = 0; i < count; i++)
        {
            float above = -y[i];
            if (above >= reach)
            {
                continue;
            }
            // RuneLite applies the object rotation after lighting. Rotate
            // only the sample coordinates, leaving the model in local axes.
            float dx = x[i], dy = z[i];
            if (diagonal)
            {
                // Many island palms have an extra eighth turn.
                float next = (dx + dy) * .70710678f;
                dy = (dy - dx) * .70710678f;
                dx = next;
            }
            for (int j = 0; j < turn; j++)
            {
                float next = dy;
                dy = -dx;
                dx = next;
            }
            float height = sample(ground, offset, center.getX() + dx, center.getY() + dy);
            if (!Float.isFinite(height))
            {
                // Leave this tree native until the whole footprint is loaded.
                return Float.NaN;
            }
            // Positive model Y goes down. Follow the slope through the feet,
            // taper into the straight trunk and leave the crown untouched.
            float follow = this == NATIVE ? Math.min(1, 1 - above / reach) : 1 - Growth.smooth(foot, trunk, above);
            // Some magic root ridges are just one unit high. Sink only
            // the open rim so the finer tips stay visible on level ground.
            float cover = this == REDWOOD ? OVERLAP * (1 - Growth.smooth(0, 56, above))
                : above > 0 || this == FERNS ? 0 : this == NATIVE ? OVERLAP / 4 : OVERLAP;
            float move = (height - base) * follow;
            most = Math.max(most, Math.abs(move));
            if (apply)
            {
                y[i] += move + cover;
            }
        }
        return most;
    }

    private float sample(int[][] heights, int offset, float x, float y)
    {
        int tileX = (int) Math.floor(x / TILE);
        int tileY = (int) Math.floor(y / TILE);
        int i = tileX + offset;
        int j = tileY + offset;
        if (i < 0 || i + 1 >= heights.length || j < 0
            || heights[i] == null || heights[i + 1] == null
            || j + 1 >= heights[i].length || j + 1 >= heights[i + 1].length)
        {
            return Float.NaN;
        }
        float u = x / TILE - tileX;
        float v = y / TILE - tileY;
        if (this != REDWOOD)
        {
            // At a sharp bank, a bilinear sample can float above the
            // actual tile. Take the lower surface of its two diagonals.
            float sw = heights[i][j];
            float east = heights[i + 1][j] - sw;
            float north = heights[i][j + 1] - sw;
            float twist = heights[i + 1][j + 1] - sw - east - north;
            float diagonal = twist > 0 ? Math.min(u, v) : Math.max(0, u + v - 1);
            return sw + east * u + north * v + twist * diagonal;
        }
        float south = heights[i][j] * (1 - u) + heights[i + 1][j] * u;
        float north = heights[i][j + 1] * (1 - u) + heights[i + 1][j + 1] * u;
        return south * (1 - v) + north * v;
    }
}
