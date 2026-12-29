package com.yayufi.retree;

import net.runelite.api.Constants;
import net.runelite.api.GameObject;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

// A farm crown and an acacia canopy both live on plane 1. Their height
// relative to the root differs, and their footprints can span several zones.
final class UpperCanopy
{
    private UpperCanopy() {}

    static GameObject find(GameObject root, int id, int rise)
    {
        WorldView view = root.getWorldView();
        LocalPoint center = root.getLocalLocation();
        boolean outer = !TreeRange.inScene(center);
        int offset = outer ? TreeRange.OFFSET : 0;
        int x = center.getSceneX() + offset;
        int y = center.getSceneY() + offset;
        byte[][][] flags = outer ? view.getScene().getExtendedTileSettings() : view.getTileSettings();
        if (flags == null || flags.length < 2 || flags[1] == null || x < 0 || x >= flags[1].length
            || flags[1][x] == null || y < 0 || y >= flags[1][x].length
            || (flags[1][x][y] & Constants.TILE_FLAG_VIS_BELOW) == 0)
        {
            return null;
        }
        Tile[][][] tiles = outer ? view.getScene().getExtendedTiles() : view.getScene().getTiles();
        if (tiles == null || tiles.length < 2 || tiles[1] == null || x >= tiles[1].length
            || tiles[1][x] == null || y >= tiles[1][x].length)
        {
            return null;
        }
        Tile tile = tiles[1][x][y];
        if (tile == null)
        {
            return null;
        }
        for (GameObject top : tile.getGameObjects())
        {
            if (top != null && top.getId() == id && top.getWorldView() == view && top.getPlane() == 1
                && center.equals(top.getLocalLocation()) && top.getZ() == root.getZ() - rise
                && top.getOrientation() == root.getOrientation())
            {
                return top;
            }
        }
        return null;
    }
}
