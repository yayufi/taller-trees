package com.yayufi.retree;

import net.runelite.api.Constants;
import net.runelite.api.GameObject;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;

// Read once per tick. Keep the range anchored to the player so turning the
// camera doesn't continually rebuild scenery zones on opposite sides.
final class TreeRange
{
    static final int OFFSET = (Constants.EXTENDED_SCENE_SIZE - Constants.SCENE_SIZE) / 2;
    private static final int TILE = Perspective.LOCAL_TILE_SIZE;
    private static final int ZONE = 8 * TILE;
    private static final int FALLBACK = 24 * TILE;
    private static final int LEAD = 4;
    private static final int RETAIN = 2 * TILE;

    private final LocalPoint origin;
    private final int limit;
    private final boolean extended;

    TreeRange(LocalPoint origin, int drawDistance, boolean extended)
    {
        this.origin = origin;
        this.limit = drawDistance >= 0
            ? (Math.min(drawDistance, Constants.EXTENDED_SCENE_SIZE) + LEAD) * TILE : 0;
        this.extended = extended;
    }

    boolean contains(GameObject tree, boolean active)
    {
        return contains(tree.getLocalLocation(), tree.getSceneMinLocation(), active);
    }

    // The renderer keeps a large tree in the zone of its first tile.
    boolean contains(LocalPoint point, Point corner, boolean active)
    {
        if (point == null || point.getWorldView() != origin.getWorldView())
        {
            return false;
        }
        if (!inScene(point) && (!extended || !inside(point.getSceneX()) || !inside(point.getSceneY())))
        {
            return false;
        }
        if (limit == 0)
        {
            return origin.distanceTo(point) <= FALLBACK;
        }
        // GPU and HD draw a square of zones. Include diagonal sight lines
        // and let existing trees travel slightly farther before releasing.
        // Trees in one zone switch together, so walking redraws it only once.
        int edge = active ? limit + RETAIN : limit;
        int x = corner == null ? point.getX() : corner.getX() * TILE;
        int y = corner == null ? point.getY() : corner.getY() * TILE;
        return gap(x, origin.getX()) <= edge && gap(y, origin.getY()) <= edge;
    }

    private static int gap(int point, int from)
    {
        int near = point & -ZONE;
        return Math.max(0, Math.max(near - from, from - near - ZONE));
    }

    // Whether the point is in the main scene rather than its outer border.
    static boolean inScene(LocalPoint point)
    {
        int x = point.getSceneX(), y = point.getSceneY();
        return x >= 0 && x < Constants.SCENE_SIZE && y >= 0 && y < Constants.SCENE_SIZE;
    }

    private static boolean inside(int tile)
    {
        return tile >= -OFFSET && tile < Constants.SCENE_SIZE + OFFSET;
    }
}
