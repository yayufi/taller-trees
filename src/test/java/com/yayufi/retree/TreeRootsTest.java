package com.yayufi.retree;

import java.util.Arrays;
import net.runelite.api.GameObject;
import net.runelite.api.ModelData;
import net.runelite.api.Scene;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class TreeRootsTest
{
    private final GameObject tree = mock(GameObject.class);
    private final Scene scene = mock(Scene.class);
    private final WorldView view = mock(WorldView.class);
    private final int[][][] heights = new int[1][105][105];

    @Before
    public void setup()
    {
        when(tree.getWorldView()).thenReturn(view);
        when(view.getScene()).thenReturn(scene);
        when(view.getTileHeights()).thenReturn(heights);
        when(tree.getLocalLocation()).thenReturn(new LocalPoint(10 * 128, 10 * 128, -1));
        when(tree.getZ()).thenReturn(-300);
        for (int[] row : heights[0])
        {
            Arrays.fill(row, -300);
        }
    }

    private ModelData mesh(float[] x, float[] y, float[] z)
    {
        ModelData data = mock(ModelData.class);
        when(data.getVerticesCount()).thenReturn(x.length);
        when(data.getVerticesX()).thenReturn(x);
        when(data.getVerticesY()).thenReturn(y);
        when(data.getVerticesZ()).thenReturn(z);
        return data;
    }

    @Test
    public void flatGroundOnlyExtendsTheFootOfTheTree()
    {
        float[] y = {0, -14, -56, -80, -384, -1679.57f};
        ModelData data = mesh(new float[y.length], y, new float[y.length]);
        assertTrue(TreeRoots.REDWOOD.fit(tree, 0, data));
        assertEquals(24, y[0], .001f);
        assertTrue(y[1] > -14 && y[1] < y[0]);
        assertArrayEquals(new float[]{-56, -80, -384, -1679.57f}, Arrays.copyOfRange(y, 2, y.length), 0);
    }

    @Test
    public void allRotationsSampleUnderTheFinalFootprintWithoutRotatingTheMesh()
    {
        heights[0][12][10] = -220;
        heights[0][10][8] = -260;
        heights[0][8][10] = -332;
        heights[0][10][12] = -364;
        float[] offsets = {80, 40, -32, -64};
        for (int turn = 0; turn < 4; turn++)
        {
            float[] x = {256, 0};
            float[] z = {0, 256};
            float[] y = {0, 0};
            assertTrue(TreeRoots.REDWOOD.fit(tree, turn, mesh(x, y, z)));
            assertEquals(offsets[turn] + 24, y[0], .001f);
            assertEquals(offsets[(turn + 3) % 4] + 24, y[1], .001f);
            assertArrayEquals(new float[]{256, 0}, x, 0);
            assertArrayEquals(new float[]{0, 256}, z, 0);
        }
    }

    @Test
    public void fourCornersInterpolateAtTheFootAndBlendIntoTheUprightTrunk()
    {
        heights[0][11][10] = -260;
        heights[0][10][11] = -220;
        heights[0][11][11] = -204;
        // A quarter tile east and half a tile north give a 47-unit drop.
        float[] y = {0, -64, -224, -384, -1600};
        float[] x = {32, 32, 32, 32, 32};
        float[] z = {64, 64, 64, 64, 64};
        assertTrue(TreeRoots.REDWOOD.fit(tree, 0, mesh(x, y, z)));
        assertArrayEquals(new float[]{71, -17, -200.5f, -384, -1600}, y, .001f);
    }

    @Test
    public void extendedHeightsIncludeTheBorderAndSupportNegativeTileCoordinates()
    {
        int[][][] extended = new int[1][185][185];
        when(scene.getTileHeights()).thenReturn(extended);
        when(tree.getLocalLocation()).thenReturn(new LocalPoint(-8 * 128, 10 * 128, -1));
        int west = TreeRange.OFFSET - 9;
        int north = TreeRange.OFFSET + 10;
        extended[0][west][north] = -220;
        extended[0][west + 1][north] = -300;
        float[] y = {0};
        assertTrue(TreeRoots.REDWOOD.fit(tree, 0, mesh(new float[]{-32}, y, new float[]{0})));
        assertEquals(20 + 24, y[0], .001f);
        when(tree.getLocalLocation()).thenReturn(new LocalPoint(10 * 128, 10 * 128, -1));
        extended[0][north][north] = -288;
        y[0] = 0;
        assertTrue(TreeRoots.REDWOOD.fit(tree, 0, mesh(new float[]{0}, y, new float[]{0})));
        assertEquals(12 + 24, y[0], .001f);
    }

    @Test
    public void unloadedOrOutOfBoundsGroundNeverWrapsToAnotherTile()
    {
        ModelData data = mesh(new float[]{-256}, new float[]{0}, new float[]{0});
        when(tree.getLocalLocation()).thenReturn(new LocalPoint(128, 1024, -1));
        assertFalse(TreeRoots.REDWOOD.fit(tree, 0, data));
        when(tree.getLocalLocation()).thenReturn(new LocalPoint(10 * 128, 10 * 128, -1));
        heights[0][9] = null;
        assertFalse(TreeRoots.REDWOOD.fit(tree, 0, data));
        when(view.getTileHeights()).thenReturn(null);
        assertFalse(TreeRoots.REDWOOD.fit(tree, 0, data));
    }

    @Test
    public void magicFollowsTheSlopeBeyondOneTileWithoutBuryingThinRootRidges()
    {
        heights[0][10][11] = -252;
        heights[0][10][12] = -204;
        float[] y = {0, -1.4f, -56, -108, -160, -244, -594};
        float[] x = new float[y.length];
        Arrays.fill(x, -144);
        assertTrue(TreeRoots.MAGIC.fit(tree, 1, mesh(x, y, new float[y.length])));
        // A quarter turn points the 144-unit root north over a 54-unit drop.
        assertArrayEquals(new float[]{78, 52.6f, -2, -81, -160, -244, -594}, y, .001f);
    }

    @Test
    public void magicRootRimClosesAgainstEitherDiagonalOfASteepBank()
    {
        when(tree.getZ()).thenReturn(-512);
        heights[0][10][10] = -512;
        heights[0][11][10] = -512;
        heights[0][10][11] = -496;
        heights[0][11][11] = -664;
        float[] y = {0, -1.4f};
        ModelData data = mesh(new float[]{64, 64}, y, new float[]{64, 64});
        assertTrue(TreeRoots.MAGIC.fit(tree, 0, data));
        // Bilinear interpolation here is 42 units above the lower diagonal.
        assertArrayEquals(new float[]{32, 6.6f}, y, .001f);
        heights[0][11][11] = -352;
        y[0] = 0;
        y[1] = -1.4f;
        assertTrue(TreeRoots.MAGIC.fit(tree, 0, data));
        assertArrayEquals(new float[]{104, 78.6f}, y, .001f);
    }

    @Test
    public void diagonalPalmFollowsTheSlopeUnderItsRotatedFoot()
    {
        heights[0][10][9] = -252;
        heights[0][11][9] = -236;
        heights[0][11][10] = -284;
        when(tree.getOrientation()).thenReturn(256);
        float[] y = {2, -256};
        ModelData data = mesh(new float[]{90.50967f, 0}, y, new float[2]);
        assertTrue(TreeRoots.PALM.fit(tree, 0, data));
        // +64 east, -64 north places the foot halfway along both slopes.
        assertArrayEquals(new float[]{2 + 32 + 24, -256}, y, .001f);
    }

    @Test
    public void tropicalFanBasesMeetTheSoilWithoutPullingDownFrondsOrHigherRings()
    {
        for (int[] fan : new int[][]{{0, 132, 372}, {-5, 136, 314}, {1, 63, 107}})
        {
            float[] x = {0, 0, 128, 128};
            float[] y = {fan[0], fan[0] - 5, -fan[1], -fan[2]};
            ModelData data = mesh(x, y, new float[4]);
            assertTrue(Palm.FAN.shape(data, 4));
            assertTrue(y[1] < -1);
            heights[0][11][10] = -240;
            assertTrue(TreeRoots.FAN.fit(tree, 0, data));
            assertEquals(24 + Math.max(0, fan[0]), y[0], .001f);
            assertEquals(fan[2] * 1.36f, -y[3], .001f);
            assertEquals((fan[2] - fan[1]) * 1.20f, y[2] - y[3], .001f);
            assertEquals(128 * 1.20f, x[2], .001f);
        }
    }

    @Test
    public void ordinaryTreesFollowTheSlopeLikeTheGameDoesAndKeepTheirCrown()
    {
        heights[0][11][10] = -220;
        heights[0][11][11] = -220;
        // The game bends the lowest 80/256 of a 1024-unit tree: 320 units.
        float[] x = {64, 64, 64, 64, 64};
        float[] y = {0, -80, -160, -320, -1024};
        assertTrue(TreeRoots.NATIVE.fit(tree, 0, mesh(x, y, new float[5])));
        assertArrayEquals(new float[]{40 + 6, -80 + 30, -160 + 20, -320, -1024}, y, .001f);
    }

    @Test
    public void onlySlopesNeedAnotherModelForAnOrdinaryTree()
    {
        ModelData data = mesh(new float[]{64, 0}, new float[]{0, -500}, new float[2]);
        assertFalse(TreeRoots.NATIVE.needsOwnModel(tree, 0, data));
        assertTrue(TreeRoots.MAGIC.needsOwnModel(tree, 0, data));
        heights[0][11][10] = -293;
        assertFalse(TreeRoots.NATIVE.needsOwnModel(tree, 0, data));
        heights[0][11][10] = -286;
        assertTrue(TreeRoots.NATIVE.needsOwnModel(tree, 0, data));
        assertArrayEquals(new float[]{0, -500}, data.getVerticesY(), 0);
        // The ground at the edge of the map may be missing. Use the level tree.
        when(view.getTileHeights()).thenReturn(null);
        assertFalse(TreeRoots.NATIVE.needsOwnModel(tree, 0, data));
    }

    @Test
    public void fernsAroundThePinesFollowTheGroundExactly()
    {
        heights[0][11][10] = -220;
        float[] y = {0, -29, -288, -1000};
        assertTrue(TreeRoots.FERNS.fit(tree, 0, mesh(new float[]{64, 64, 64, 64}, y, new float[4])));
        assertArrayEquals(new float[]{40, 11, -288, -1000}, y, .001f);
    }

    @Test
    public void onlyTreesThatReplaceTheOriginalFollowTheGround()
    {
        for (Crown crown : Crown.values())
        {
            boolean fitted = crown.isPalm() || crown == Crown.MAGIC || crown == Crown.PRIF_MAGICTREE
                || crown.name().startsWith("TLATI_") || crown.name().startsWith("REDWOOD");
            TreeRoots terrain = crown.terrain();
            if (fitted)
            {
                assertTrue(crown.name(), terrain != null && terrain != TreeRoots.NATIVE && terrain != TreeRoots.FERNS);
            }
            else if (crown.name().startsWith("AUBURN_PINE"))
            {
                assertEquals(crown.name(), TreeRoots.FERNS, terrain);
            }
            else
            {
                boolean whole = crown.completeTree() && crown.upperObject() == -1;
                assertEquals(crown.name(), whole ? TreeRoots.NATIVE : null, terrain);
            }
        }
    }
}
