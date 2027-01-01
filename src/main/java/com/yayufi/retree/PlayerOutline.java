package com.yayufi.retree;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.GameObject;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Projection;
import net.runelite.api.Renderable;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.Tile;
import net.runelite.api.WallObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

// Draws the player in white, but only on the pixels where a taller tree is in
// front. It compares the distance to both in a small box around the player.
class PlayerOutline extends Overlay
{
    private static final int FILL = 0x28FFFFFF;
    private static final int EDGE = 0x68FFFFFF;
    private static final int MARGIN = 2;
    private static final int CLOSE_UP = 200;
    private static final float NEAR = 50;
    // Room for the character's height, weapon and animation.
    private static final int REACH = 128;
    // Faces with these transparencies are never drawn.
    private static final int INVISIBLE = 253;

    private final Client client;
    private final RetreePlugin plugin;
    private final TallerTreesConfig config;
    private final List<Shape> covers = new ArrayList<>();
    private final Map<Integer, boolean[]> leaves = new HashMap<>();

    private float cameraX, cameraY, cameraZ, yawSin, yawCos, pitchSin, pitchCos, scale, middleX, middleY;

    // The box on the screen. A larger depth is closer, and 0 is empty.
    private int left, top, width, height;
    private float[] depth = new float[0];
    private boolean[] covered = new boolean[0];
    // Pixels of the player that are still visible, and how far away the last of them is.
    private int visible;
    private float farthest;
    // The same per row, with the first and last column that the player is in.
    private int[] rowVisible = new int[0], rowFirst = new int[0], rowLast = new int[0];
    private BufferedImage image;

    // Vertices relative to the camera, with z going away from it.
    private float[] x = new float[0], y = new float[0], z = new float[0];

    // The leaf picture on the current face, and where each point in view falls on it.
    private boolean[] picture;
    private int pictureSize, pictureA, pictureB, pictureC;
    private float ux, uy, uz, uStart, vx, vy, vz, vStart;

    private enum Pass { PLAYER, TREE, WALL }

    private static final class Shape
    {
        final Model model;
        final int x, y, z, orientation;

        Shape(Model model, int x, int y, int z, int orientation)
        {
            this.model = model;
            this.x = x;
            this.y = y;
            this.z = z;
            this.orientation = orientation;
        }
    }

    @Inject
    PlayerOutline(Client client, RetreePlugin plugin, TallerTreesConfig config)
    {
        super(plugin);
        this.client = client;
        this.plugin = plugin;
        this.config = config;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_SCENE);
        // After tile plugins that erase overlays in front of the player. Tile
        // Layers does that last, one above the highest priority.
        setPriority(PRIORITY_HIGHEST + 2);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        WorldView view = client.getTopLevelWorldView();
        Player player = client.getLocalPlayer();
        if (!config.outlineBehindTrees() || view == null || player == null || !plugin.replacesTrees())
        {
            return null;
        }
        LocalPoint point = player.getLocalLocation();
        LocalPoint shore = RetreePlugin.position(view, player);
        WorldView deck = player.getWorldView();
        if (point == null || shore == null || deck == null)
        {
            return null;
        }
        aim();
        int ground = Perspective.getTileHeight(client, shore, view.getPlane());
        covers.clear();
        plugin.forEachTree((tree, visual) -> cover(tree, visual, shore, ground));
        if (covers.isEmpty())
        {
            return null;
        }

        Model model = player.getModel();
        if (model == null)
        {
            return null;
        }
        int foot = Perspective.getFootprintTileHeight(client, point, deck.getPlane(), player.getFootprintSize())
            - player.getAnimationHeightOffset();
        Projection projection = deck.isTopLevel() ? null : deck.getCanvasProjection();
        if (!deck.isTopLevel() && projection == null)
        {
            return null;
        }
        project(new Shape(model, point.getX(), point.getY(), foot, player.getCurrentOrientation()), projection);
        if (!box(model.getVerticesCount()))
        {
            return null;
        }
        raster(model, Pass.PLAYER);
        measure();
        int total = visible;
        for (int i = 0; i < covers.size() && visible > 0; i++)
        {
            project(covers.get(i), null);
            raster(covers.get(i).model, Pass.TREE);
        }
        if (visible < total)
        {
            walls(view, shore);
            paint(graphics);
        }
        covers.clear();
        return null;
    }

    private void aim()
    {
        float pitch = client.getCameraFpPitch(), yaw = client.getCameraFpYaw();
        pitchSin = (float) Math.sin(pitch);
        pitchCos = (float) Math.cos(pitch);
        yawSin = (float) Math.sin(yaw);
        yawCos = (float) Math.cos(yaw);
        cameraX = client.getCameraFpX();
        cameraY = client.getCameraFpY();
        cameraZ = client.getCameraFpZ();
        scale = client.getScale();
        middleX = client.getViewportXOffset() + client.getViewportWidth() / 2f;
        middleY = client.getViewportYOffset() + client.getViewportHeight() / 2f;
    }

    // Most trees are far from the line between the player and the camera, or
    // below it. Rule those out before looking at a single face.
    private void cover(GameObject tree, RuneLiteObject visual, LocalPoint player, int ground)
    {
        Model model = visual.getModel();
        if (model == null)
        {
            return;
        }
        model.calculateBoundsCylinder();
        float reach = model.getXYZMag() + REACH;
        float dx = cameraX - player.getX(), dy = cameraY - player.getY();
        float tx = visual.getX() - player.getX(), ty = visual.getY() - player.getY();
        float length = (float) Math.hypot(dx, dy);
        float along = length == 0 ? 0 : (tx * dx + ty * dy) / length;
        float nearest = Math.max(0, Math.min(length, along));
        float across = (float) Math.sqrt(Math.max(0, tx * tx + ty * ty - along * along));
        if (Math.hypot(along - nearest, across) > reach)
        {
            return;
        }
        // Up is negative. The line climbs from the player's feet to the camera.
        float start = length == 0 ? 0 : Math.max(0, along - reach) / length;
        if (cameraZ < ground && ground + (cameraZ - ground) * start < visual.getZ() - model.getModelHeight() - REACH)
        {
            return;
        }
        covers.add(new Shape(model, visual.getX(), visual.getY(), visual.getZ(), visual.getOrientation()));
        if (plugin.keepsOriginal(tree))
        {
            add(tree.getRenderable(), tree.getX(), tree.getY(), tree.getZ(), tree.getModelOrientation());
        }
    }

    private void add(Renderable renderable, int px, int py, int pz, int orientation)
    {
        Model model = renderable == null ? null
            : renderable instanceof Model ? (Model) renderable : renderable.getModel();
        if (model != null)
        {
            covers.add(new Shape(model, px, py, pz, orientation));
        }
    }

    private void project(Shape shape, Projection projection)
    {
        int count = shape.model.getVerticesCount();
        if (x.length < count)
        {
            x = new float[count];
            y = new float[count];
            z = new float[count];
        }
        float[] mx = shape.model.getVerticesX(), my = shape.model.getVerticesY(), mz = shape.model.getVerticesZ();
        int turn = shape.orientation & 2047;
        float sin = Perspective.SINE[turn] / 65536f, cos = Perspective.COSINE[turn] / 65536f;
        float[] out = new float[3];
        for (int i = 0; i < count; i++)
        {
            float px = shape.x + mx[i] * cos + mz[i] * sin;
            float py = shape.y + mz[i] * cos - mx[i] * sin;
            float pz = shape.z + my[i];
            if (projection != null)
            {
                // The deck of a boat moves and turns on its own.
                float[] p = projection.project(px, pz, py, out);
                x[i] = p[0];
                y[i] = p[1];
                z[i] = p[2];
                continue;
            }
            px -= cameraX;
            py -= cameraY;
            pz -= cameraZ;
            float away = py * yawCos - px * yawSin;
            x[i] = px * yawCos + py * yawSin;
            y[i] = pz * pitchCos - away * pitchSin;
            z[i] = away * pitchCos + pz * pitchSin;
        }
    }

    private boolean box(int count)
    {
        float west = Float.POSITIVE_INFINITY, east = Float.NEGATIVE_INFINITY;
        float north = Float.POSITIVE_INFINITY, south = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < count; i++)
        {
            if (z[i] < NEAR)
            {
                return false;
            }
            float sx = middleX + x[i] * scale / z[i], sy = middleY + y[i] * scale / z[i];
            west = Math.min(west, sx);
            east = Math.max(east, sx);
            north = Math.min(north, sy);
            south = Math.max(south, sy);
        }
        // Empty pixels on every side, for the edge.
        left = Math.max(client.getViewportXOffset(), (int) Math.floor(west)) - MARGIN;
        top = Math.max(client.getViewportYOffset(), (int) Math.floor(north)) - MARGIN;
        width = Math.min(client.getViewportXOffset() + client.getViewportWidth(), (int) Math.ceil(east)) + MARGIN - left;
        height = Math.min(client.getViewportYOffset() + client.getViewportHeight(), (int) Math.ceil(south)) + MARGIN - top;
        if (count == 0 || width <= 2 * MARGIN || height <= 2 * MARGIN)
        {
            return false;
        }
        int size = width * height;
        if (depth.length < size)
        {
            depth = new float[size];
            covered = new boolean[size];
        }
        Arrays.fill(depth, 0, size, 0);
        Arrays.fill(covered, 0, size, false);
        return true;
    }

    private void raster(Model model, Pass pass)
    {
        int[] a = model.getFaceIndices1(), b = model.getFaceIndices2(), c = model.getFaceIndices3();
        int[] colors = model.getFaceColors3();
        byte[] alpha = model.getFaceTransparencies();
        short[] textures = model.getFaceTextures();
        byte[] corners = model.getTextureFaces();
        for (int i = 0, count = model.getFaceCount(); i < count; i++)
        {
            if (colors[i] == -2 || (alpha != null && (alpha[i] & 255) >= INVISIBLE))
            {
                continue;
            }
            picture = pass != Pass.TREE || textures == null || textures[i] == -1 ? null : leaves(textures[i]);
            if (picture != null)
            {
                pictureSize = (int) Math.sqrt(picture.length);
                boolean own = corners == null || corners[i] == -1;
                int corner = own ? i : corners[i] & 255;
                pictureA = (own ? a : model.getTexIndices1())[corner];
                pictureB = (own ? b : model.getTexIndices2())[corner];
                pictureC = (own ? c : model.getTexIndices3())[corner];
            }
            clip(a[i], b[i], c[i], pass);
        }
    }

    // Leaves are pictures with gaps. Where the gaps are wide, like at the lower
    // edge, the player is in plain sight. Small ones count as covered, or the
    // outline would break into dots. So each pixel looks at the area around it.
    private boolean[] leaves(int texture)
    {
        return leaves.computeIfAbsent(texture, id ->
        {
            int[] pixels = client.getTextureProvider().load(id);
            if (pixels == null)
            {
                return null;
            }
            int size = (int) Math.sqrt(pixels.length), reach = size / 16;
            int[] rows = new int[size * size];
            for (int i = 0; i < rows.length; i++)
            {
                for (int d = -reach; d <= reach; d++)
                {
                    rows[i] += pixels[i / size * size + Math.max(0, Math.min(size - 1, i % size + d))] == 0 ? 0 : 1;
                }
            }
            boolean[] result = new boolean[rows.length];
            for (int i = 0; i < result.length; i++)
            {
                int sum = 0;
                for (int d = -reach; d <= reach; d++)
                {
                    sum += rows[Math.floorMod(i / size + d, size) * size + i % size];
                }
                result[i] = sum * 2 > (2 * reach + 1) * (2 * reach + 1);
            }
            return result;
        });
    }

    // Lays the leaf picture over the face: its top left corner is on vertex a, its
    // top right corner on b and its bottom left corner on c.
    private void lay(int a, int b, int c)
    {
        float bx = x[b] - x[a], by = y[b] - y[a], bz = z[b] - z[a];
        float cx = x[c] - x[a], cy = y[c] - y[a], cz = z[c] - z[a];
        float bb = bx * bx + by * by + bz * bz, cc = cx * cx + cy * cy + cz * cz, bc = bx * cx + by * cy + bz * cz;
        float area = bb * cc - bc * bc;
        if (area == 0)
        {
            picture = null;
            return;
        }
        float ub = cc / area, uc = -bc / area, vb = -bc / area, vc = bb / area;
        ux = bx * ub + cx * uc;
        uy = by * ub + cy * uc;
        uz = bz * ub + cz * uc;
        uStart = ux * x[a] + uy * y[a] + uz * z[a];
        vx = bx * vb + cx * vc;
        vy = by * vb + cy * vc;
        vz = bz * vb + cz * vc;
        vStart = vx * x[a] + vy * y[a] + vz * z[a];
    }

    private boolean gap(int i, float near)
    {
        float px = (i % width + left + .5f - middleX) / scale, py = (i / width + top + .5f - middleY) / scale;
        float u = (px * ux + py * uy + uz) / near - uStart, v = (px * vx + py * vy + vz) / near - vStart;
        int size = pictureSize;
        int column = Math.max(0, Math.min(size - 1, (int) (u * size)));
        int row = Math.floorMod((int) Math.floor(v * size), size);
        return !picture[row * size + column];
    }

    // A tree right next to the camera can be partly behind it.
    private void clip(int a, int b, int c, Pass pass)
    {
        int behind = (z[a] < NEAR ? 1 : 0) + (z[b] < NEAR ? 1 : 0) + (z[c] < NEAR ? 1 : 0);
        if (behind == 3)
        {
            return;
        }
        if (behind == 0)
        {
            fill(x[a], y[a], z[a], x[b], y[b], z[b], x[c], y[c], z[c], pass);
            return;
        }
        // Turn the corners so that a is the odd one out.
        boolean odd = behind == 2;
        while ((z[a] >= NEAR) != odd)
        {
            int next = a;
            a = b;
            b = c;
            c = next;
        }
        float t = (NEAR - z[a]) / (z[b] - z[a]), u = (NEAR - z[a]) / (z[c] - z[a]);
        float bx = x[a] + (x[b] - x[a]) * t, by = y[a] + (y[b] - y[a]) * t;
        float cx = x[a] + (x[c] - x[a]) * u, cy = y[a] + (y[c] - y[a]) * u;
        if (odd)
        {
            fill(x[a], y[a], z[a], bx, by, NEAR, cx, cy, NEAR, pass);
            return;
        }
        fill(bx, by, NEAR, x[b], y[b], z[b], x[c], y[c], z[c], pass);
        fill(bx, by, NEAR, x[c], y[c], z[c], cx, cy, NEAR, pass);
    }

    private void fill(float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz, Pass pass)
    {
        if (pass != Pass.PLAYER && az > farthest && bz > farthest && cz > farthest)
        {
            return;
        }
        az = 1 / az;
        bz = 1 / bz;
        cz = 1 / cz;
        ax = middleX - left + ax * scale * az;
        ay = middleY - top + ay * scale * az;
        bx = middleX - left + bx * scale * bz;
        by = middleY - top + by * scale * bz;
        cx = middleX - left + cx * scale * cz;
        cy = middleY - top + cy * scale * cz;
        float area = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay);
        int west = Math.max(MARGIN, (int) Math.floor(Math.min(ax, Math.min(bx, cx))));
        int east = Math.min(width - MARGIN - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx))));
        int north = Math.max(MARGIN, (int) Math.floor(Math.min(ay, Math.min(by, cy))));
        int south = Math.min(height - MARGIN - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy))));
        // The game doesn't draw faces seen from the back, like leaves around the camera.
        if (area >= 0 || west > east || north > south)
        {
            return;
        }
        if (picture != null)
        {
            lay(pictureA, pictureB, pictureC);
        }
        // Each weight changes by the same amount for every pixel to the right.
        float stepB = (cy - ay) / area, stepC = (ay - by) / area;
        for (int row = north; row <= south; row++)
        {
            if (pass == Pass.TREE && rowVisible[row] == 0)
            {
                continue;
            }
            float py = row + .5f - ay, px = west + .5f - ax;
            float v = (px * (cy - ay) - py * (cx - ax)) / area;
            float w = (py * (bx - ax) - px * (by - ay)) / area;
            // Find where the row enters and leaves the face, instead of testing every pixel.
            float first = Math.max(enter(v, stepB), Math.max(enter(w, stepC), enter(1 - v - w, -stepB - stepC)));
            float last = Math.min(leave(v, stepB), Math.min(leave(w, stepC), leave(1 - v - w, -stepB - stepC)));
            if (pass != Pass.PLAYER)
            {
                first = Math.max(first, rowFirst[row] - west);
                last = Math.min(last, rowLast[row] - west);
            }
            int from = (int) Math.ceil(Math.max(0, first)), to = (int) Math.floor(Math.min(east - west, last));
            // A row outside a face with a level edge would start at infinity.
            if (from > to)
            {
                continue;
            }
            float near = az + (bz - az) * (v + stepB * from) + (cz - az) * (w + stepC * from);
            float step = (bz - az) * stepB + (cz - az) * stepC;
            int start = row * width + west;
            for (int i = start + from, end = start + to; i <= end; i++, near += step)
            {
                if (pass == Pass.PLAYER)
                {
                    if (near > depth[i])
                    {
                        depth[i] = near;
                    }
                }
                else if (near > depth[i] && depth[i] > 0 && covered[i] == (pass == Pass.WALL)
                    && (picture == null || !gap(i, near)))
                {
                    covered[i] = !covered[i];
                    int change = covered[i] ? -1 : 1;
                    visible += change;
                    rowVisible[row] += change;
                }
            }
        }
    }

    // How many pixels to the right a weight becomes positive, and stops being so.
    private static float enter(float weight, float step)
    {
        return step > 0 ? -weight / step : step == 0 && weight < 0 ? Float.POSITIVE_INFINITY : 0;
    }

    private static float leave(float weight, float step)
    {
        return step < 0 ? -weight / step : Float.POSITIVE_INFINITY;
    }

    private void measure()
    {
        if (rowVisible.length < height)
        {
            rowVisible = new int[height];
            rowFirst = new int[height];
            rowLast = new int[height];
        }
        visible = 0;
        float lowest = Float.POSITIVE_INFINITY;
        for (int row = 0; row < height; row++)
        {
            int count = 0, first = width, last = -1;
            for (int column = 0; column < width; column++)
            {
                float near = depth[row * width + column];
                if (near > 0)
                {
                    if (count++ == 0)
                    {
                        first = column;
                    }
                    last = column;
                    if (near < lowest)
                    {
                        lowest = near;
                    }
                }
            }
            rowVisible[row] = count;
            rowFirst[row] = first;
            rowLast[row] = last;
            visible += count;
        }
        farthest = 1 / lowest;
    }

    // Behind a wall the player is hidden anyway. Don't draw on top of it.
    private void walls(WorldView view, LocalPoint player)
    {
        Tile[][][] tiles = view.getScene().getTiles();
        int plane = view.getPlane();
        if (tiles == null || plane < 0 || plane >= tiles.length || tiles[plane] == null)
        {
            return;
        }
        int px = player.getSceneX(), py = player.getSceneY();
        float dx = (cameraX - player.getX()) / Perspective.LOCAL_TILE_SIZE;
        float dy = (cameraY - player.getY()) / Perspective.LOCAL_TILE_SIZE;
        float length = (float) Math.hypot(dx, dy);
        int cx = Math.round(px + dx), cy = Math.round(py + dy);
        for (int tx = Math.max(0, Math.min(px, cx) - 1);
            tx <= Math.min(Constants.SCENE_SIZE - 1, Math.max(px, cx) + 1) && tx < tiles[plane].length; tx++)
        {
            for (int ty = Math.max(0, Math.min(py, cy) - 1);
                ty <= Math.min(Constants.SCENE_SIZE - 1, Math.max(py, cy) + 1) && ty < tiles[plane][tx].length; ty++)
            {
                float off = Math.abs((tx - px) * dy - (ty - py) * dx) / Math.max(1, length);
                Tile tile = tiles[plane][tx][ty];
                WallObject wall = tile == null || off > 2 ? null : tile.getWallObject();
                if (wall != null)
                {
                    covers.clear();
                    add(wall.getRenderable1(), wall.getX(), wall.getY(), wall.getZ(), 0);
                    add(wall.getRenderable2(), wall.getX(), wall.getY(), wall.getZ(), 0);
                    for (Shape side : covers)
                    {
                        project(side, null);
                        raster(side.model, Pass.WALL);
                    }
                }
            }
        }
    }

    private void paint(Graphics2D graphics)
    {
        if (image == null || image.getWidth() < width || image.getHeight() < height)
        {
            image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        }
        int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        int line = height > CLOSE_UP ? MARGIN : 1;
        for (int row = 0; row < height; row++)
        {
            int out = row * image.getWidth();
            for (int i = row * width, end = i + width; i < end; i++)
            {
                int color = 0;
                if (covered[i])
                {
                    boolean edge = depth[i - line] == 0 || depth[i + line] == 0
                        || depth[i - line * width] == 0 || depth[i + line * width] == 0;
                    color = edge ? EDGE : FILL;
                }
                pixels[out++] = color;
            }
        }
        graphics.drawImage(image, left, top, left + width, top + height, 0, 0, width, height, null);
    }
}
