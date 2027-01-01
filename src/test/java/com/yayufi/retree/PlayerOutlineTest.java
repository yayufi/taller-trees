package com.yayufi.retree;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.function.BiConsumer;
import net.runelite.api.*;
import net.runelite.api.coords.LocalPoint;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

// The camera is 1000 units south of the player and looks straight north, so
// one unit at the player is one pixel. The player is 60 wide and 200 tall,
// from 370 to 430 across and from 200 to 400 down.
public class PlayerOutlineTest
{
    private static final int NOTHING = 0;
    private static final int FILL = 0x28FFFFFF;
    private static final int EDGE = 0x68FFFFFF;

    private final Client client = mock(Client.class);
    private final RetreePlugin plugin = mock(RetreePlugin.class);
    private final TallerTreesConfig config = mock(TallerTreesConfig.class);
    private final WorldView view = mock(WorldView.class);
    private final Scene scene = mock(Scene.class);
    private final Player player = mock(Player.class);
    private final GameObject tree = mock(GameObject.class);
    private final RuneLiteObject visual = mock(RuneLiteObject.class);
    private final LocalPoint home = new LocalPoint(3200, 3200, -1);
    private final Tile[][][] tiles = new Tile[4][104][104];

    @Before
    public void setup()
    {
        when(config.outlineBehindTrees()).thenReturn(true);
        when(plugin.replacesTrees()).thenReturn(true);
        doAnswer(inv ->
        {
            inv.<BiConsumer<GameObject, RuneLiteObject>>getArgument(0).accept(tree, visual);
            return null;
        }).when(plugin).forEachTree(any());

        when(client.getTopLevelWorldView()).thenReturn(view);
        when(client.getWorldView(-1)).thenReturn(view);
        when(client.getLocalPlayer()).thenReturn(player);
        when(client.getCameraFpX()).thenReturn(3200f);
        when(client.getCameraFpY()).thenReturn(2200f);
        when(client.getCameraFpZ()).thenReturn(-100f);
        when(client.getScale()).thenReturn(1000);
        when(client.getViewportWidth()).thenReturn(800);
        when(client.getViewportHeight()).thenReturn(600);
        when(view.isTopLevel()).thenReturn(true);
        when(view.getSizeX()).thenReturn(104);
        when(view.getSizeY()).thenReturn(104);
        when(view.getTileSettings()).thenReturn(new byte[4][105][105]);
        when(view.getTileHeights()).thenReturn(new int[4][105][105]);
        when(view.getScene()).thenReturn(scene);
        when(scene.getTiles()).thenReturn(tiles);

        Model body = panel(-30, 30, -200, 0);
        when(player.getModel()).thenReturn(body);
        when(player.getWorldView()).thenReturn(view);
        when(player.getLocalLocation()).thenReturn(home);
        tree(panel(-300, 0, -400, 200), 200);
    }

    // A flat rectangle that faces the camera.
    private static Model panel(float west, float east, float top, float bottom)
    {
        Model model = mock(Model.class);
        when(model.getVerticesCount()).thenReturn(4);
        when(model.getVerticesX()).thenReturn(new float[]{west, east, east, west});
        when(model.getVerticesY()).thenReturn(new float[]{top, top, bottom, bottom});
        when(model.getVerticesZ()).thenReturn(new float[4]);
        when(model.getFaceCount()).thenReturn(2);
        when(model.getFaceIndices1()).thenReturn(new int[]{0, 0});
        when(model.getFaceIndices2()).thenReturn(new int[]{2, 3});
        when(model.getFaceIndices3()).thenReturn(new int[]{1, 2});
        when(model.getFaceColors3()).thenReturn(new int[2]);
        when(model.getXYZMag()).thenReturn((int) Math.max(Math.abs(west), Math.abs(east)));
        when(model.getModelHeight()).thenReturn((int) -top);
        return model;
    }

    private void tree(Model model, int south)
    {
        when(visual.getModel()).thenReturn(model);
        when(visual.getX()).thenReturn(home.getX());
        when(visual.getY()).thenReturn(home.getY() - south);
    }

    private static void turnAround(Model model)
    {
        int[] second = model.getFaceIndices2(), third = model.getFaceIndices3();
        when(model.getFaceIndices2()).thenReturn(third);
        when(model.getFaceIndices3()).thenReturn(second);
    }

    private BufferedImage draw()
    {
        BufferedImage screen = new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = screen.createGraphics();
        new PlayerOutline(client, plugin, config).render(graphics);
        graphics.dispose();
        return screen;
    }

    private void assertHidden(String reason)
    {
        BufferedImage screen = draw();
        for (int y = 0; y < 600; y++)
        {
            for (int x = 0; x < 800; x++)
            {
                assertEquals(reason + " at " + x + ", " + y, NOTHING, screen.getRGB(x, y));
            }
        }
    }

    private void assertColor(int color, BufferedImage screen, int x, int y)
    {
        assertEquals(x + ", " + y, Integer.toHexString(color), Integer.toHexString(screen.getRGB(x, y)));
    }

    @Test
    public void onlyTheCoveredPartTurnsWhite()
    {
        BufferedImage screen = draw();
        for (int y = 210; y < 390; y++)
        {
            assertColor(NOTHING, screen, 368, y);
            assertColor(EDGE, screen, 370, y);
            assertColor(FILL, screen, 385, y);
            // No line where the tree ends, and nothing on the visible half.
            assertColor(FILL, screen, 398, y);
            assertColor(NOTHING, screen, 402, y);
            assertColor(NOTHING, screen, 429, y);
        }
        assertColor(EDGE, screen, 385, 200);
        assertColor(NOTHING, screen, 385, 197);
    }

    @Test
    public void aLevelEdgeBetweenTwoRowsStillCovers()
    {
        // The top of the tree is at 275.75, below the middle of its first row.
        tree(panel(-300, 0, -119.4f, 200), 200);
        BufferedImage screen = draw();
        for (int y = 210; y < 390; y++)
        {
            assertColor(y < 276 ? NOTHING : FILL, screen, 385, y);
        }
    }

    @Test
    public void drawsAfterPluginsThatEraseOverlaysInFrontOfThePlayer()
    {
        // Tile Layers does it at 2, and Improved Tile Indicators at 0.6.
        assertTrue(new PlayerOutline(client, plugin, config).getPriority() > 2);
    }

    @Test
    public void treesThatDoNotCoverThePlayerDrawNothing()
    {
        tree(panel(-300, 300, -400, 200), -200);
        assertHidden("behind the player");
        tree(panel(-300, -60, -400, 200), 200);
        assertHidden("next to the player");
        tree(panel(-300, 300, -400, 200), 1200);
        assertHidden("behind the camera");
        when(client.getCameraFpZ()).thenReturn(-1500f);
        tree(panel(-300, 300, -200, 0), 700);
        assertHidden("below the view");
    }

    @Test
    public void leavesSeenFromInsideDoNotCount()
    {
        Model leaves = panel(-300, 300, -400, 200);
        turnAround(leaves);
        tree(leaves, 200);
        assertHidden("back of the leaves");
    }

    @Test
    public void aBranchPassingThroughThePlayerCoversOnlyWhereItIsInFront()
    {
        Model branch = panel(-300, 300, -400, 200);
        when(branch.getVerticesZ()).thenReturn(new float[]{-200, 200, 200, -200});
        tree(branch, 0);
        BufferedImage screen = draw();
        assertColor(FILL, screen, 385, 300);
        assertColor(NOTHING, screen, 415, 300);
    }

    @Test
    public void emptyFacesDoNotCount()
    {
        Model leaves = visual.getModel();
        when(leaves.getFaceTransparencies()).thenReturn(new byte[]{(byte) 254, (byte) 255});
        assertHidden("invisible");
        when(leaves.getFaceTransparencies()).thenReturn(null);
        when(leaves.getFaceColors3()).thenReturn(new int[]{-2, -2});
        assertHidden("not drawn");
    }

    private void picture(int... pixels)
    {
        TextureProvider textures = mock(TextureProvider.class);
        when(client.getTextureProvider()).thenReturn(textures);
        when(textures.load(34)).thenReturn(pixels);
        Model leaves = visual.getModel();
        when(leaves.getFaceTextures()).thenReturn(new short[]{34, 34});
        // The picture hangs straight, on the first of two sets of corners.
        when(leaves.getTextureFaces()).thenReturn(new byte[2]);
        when(leaves.getTexIndices1()).thenReturn(new int[]{0, 0});
        when(leaves.getTexIndices2()).thenReturn(new int[]{1, 2});
        when(leaves.getTexIndices3()).thenReturn(new int[]{3, 1});
    }

    @Test
    public void wideGapsInTheLeavesLeaveThePlayerInSight()
    {
        picture(5, 5, 0, 0);
        BufferedImage screen = draw();
        assertColor(FILL, screen, 385, 290);
        assertColor(NOTHING, screen, 385, 310);
        picture(0, 5, 0, 5);
        screen = draw();
        assertColor(FILL, screen, 385, 290);
        assertColor(FILL, screen, 385, 310);
        picture(5, 0, 5, 0);
        assertHidden("only the far side has leaves");
        picture((int[]) null);
        assertColor(FILL, draw(), 385, 300);

        // Without corners of its own, each face starts at its first vertex.
        when(visual.getModel().getTextureFaces()).thenReturn(null);
        picture(0, 0, 0, 0);
        assertHidden("empty");
    }

    @Test
    public void smallGapsAndSingleStarsDoNotBreakTheOutline()
    {
        int[] gaps = new int[32 * 32], stars = new int[32 * 32];
        java.util.Arrays.fill(gaps, 5);
        for (int i = 0; i < gaps.length; i += 7)
        {
            gaps[i] = 0;
            stars[i] = 5;
        }
        picture(gaps);
        BufferedImage screen = draw();
        for (int y = 210; y < 390; y++)
        {
            assertColor(FILL, screen, 385, y);
        }
        picture(stars);
        assertHidden("stars");
    }

    @Test
    public void aTreeAroundTheCameraStillCovers()
    {
        // It leans from behind the camera, high up, to the player's feet.
        Model leaning = panel(-300, 0, -600, 100);
        when(leaning.getVerticesZ()).thenReturn(new float[]{-900, -900, 100, 100});
        when(leaning.getXYZMag()).thenReturn(950);
        tree(leaning, 200);
        BufferedImage screen = draw();
        assertColor(FILL, screen, 385, 230);
        assertColor(NOTHING, screen, 415, 230);

        // The same the other way round, with only one corner behind the camera.
        when(leaning.getVerticesZ()).thenReturn(new float[]{-900, 0, 100, 100});
        assertColor(FILL, draw(), 385, 300);
    }

    @Test
    public void theOriginalTreeUnderneathCountsWhereTheGameStillDrawsIt()
    {
        tree(panel(-300, -60, -400, 200), 200);
        Model original = panel(-300, 0, -400, 200);
        Renderable renderable = mock(Renderable.class);
        when(renderable.getModel()).thenReturn(original);
        when(tree.getRenderable()).thenReturn(renderable);
        when(tree.getX()).thenReturn(home.getX());
        when(tree.getY()).thenReturn(home.getY() - 200);
        assertHidden("replaced");
        when(plugin.keepsOriginal(tree)).thenReturn(true);
        assertColor(FILL, draw(), 385, 300);
    }

    @Test
    public void nothingShowsThroughWalls()
    {
        Model bricks = panel(-300, 300, -100, 0);
        WallObject wall = mock(WallObject.class);
        when(wall.getRenderable1()).thenReturn(bricks);
        when(wall.getX()).thenReturn(home.getX());
        when(wall.getY()).thenReturn(home.getY() - 64);
        Tile tile = mock(Tile.class);
        when(tile.getWallObject()).thenReturn(wall);
        tiles[0][25][24] = tile;
        BufferedImage screen = draw();
        assertColor(FILL, screen, 385, 250);
        assertColor(NOTHING, screen, 385, 350);
    }

    @Test
    public void aPlayerOnABoatIsPlacedByTheBoat()
    {
        WorldView deck = mock(WorldView.class);
        WorldEntity boat = mock(WorldEntity.class);
        Projection projection = mock(Projection.class);
        LocalPoint seat = new LocalPoint(640, 640, 7);
        when(client.getWorldView(7)).thenReturn(deck);
        when(deck.getId()).thenReturn(7);
        when(deck.getTileSettings()).thenReturn(new byte[4][105][105]);
        when(player.getWorldView()).thenReturn(deck);
        when(player.getLocalLocation()).thenReturn(seat);
        @SuppressWarnings("unchecked")
        IndexedObjectSet<WorldEntity> boats = mock(IndexedObjectSet.class);
        doReturn(boats).when(view).worldEntities();
        doReturn(boat).when(boats).byIndex(7);
        when(boat.transformToMainWorld(seat)).thenReturn(home);
        assertHidden("no projection yet");

        // The deck floats 40 above the ground, so everything moves up.
        when(deck.getCanvasProjection()).thenReturn(projection);
        when(projection.project(anyFloat(), anyFloat(), anyFloat(), any())).thenAnswer(inv -> new float[]{
            inv.<Float>getArgument(0) - 640, inv.<Float>getArgument(1) - 40 + 100,
            inv.<Float>getArgument(2) - 640 + 1000});
        BufferedImage screen = draw();
        assertColor(FILL, screen, 385, 170);
        assertColor(NOTHING, screen, 385, 370);
        assertColor(NOTHING, screen, 415, 170);
    }

    @Test
    public void theSettingAndSoftwareRenderingTurnItOff()
    {
        when(config.outlineBehindTrees()).thenReturn(false);
        assertHidden("setting off");
        when(config.outlineBehindTrees()).thenReturn(true);
        when(plugin.replacesTrees()).thenReturn(false);
        assertHidden("software rendering");
        verify(plugin, never()).forEachTree(any());
    }
}
