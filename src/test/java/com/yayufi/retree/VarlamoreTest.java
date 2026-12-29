package com.yayufi.retree;

import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ObjectID;
import org.junit.Test;

import static com.yayufi.retree.CrownModels.build;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class VarlamoreTest
{
    private static final float EPSILON = .001f;
    private final Client client = mock(Client.class);
    private final Model lit = mock(Model.class);
    private static final int[] WOOD = {10, 11, 12, 23, 27, 29, 31};
    private static final int[] BRANCHES = {144, 143, 142, 145, 166, 165, 163};

    static void acaciaEdges(ModelData trunk, ModelData canopy)
    {
        // Synthetic matching rings. No game models are needed by the tests.
        for (int i = 0; i < WOOD.length; i++)
        {
            double angle = 2 * Math.PI * i / WOOD.length;
            trunk.getVerticesX()[WOOD[i]] = canopy.getVerticesX()[BRANCHES[i]] = (float) Math.cos(angle) * 18;
            trunk.getVerticesY()[WOOD[i]] = canopy.getVerticesY()[BRANCHES[i]] = -170;
            trunk.getVerticesZ()[WOOD[i]] = canopy.getVerticesZ()[BRANCHES[i]] = (float) Math.sin(angle) * 18;
        }
    }

    // Simulate the native model scale and translation on detached test vertices.
    // This checks the final dimensions, including each definition's own scale.
    private ModelData mesh(int id, int vertices, int faces, int height)
    {
        ModelData original = mock(ModelData.class);
        ModelData copy = mock(ModelData.class, RETURNS_SELF);
        when(client.loadModelData(id)).thenReturn(original);
        when(original.getVerticesCount()).thenReturn(vertices);
        when(original.getFaceCount()).thenReturn(faces);
        when(original.getVerticesX()).thenReturn(new float[vertices]);
        when(original.getVerticesY()).thenReturn(new float[vertices]);
        when(original.getVerticesZ()).thenReturn(new float[vertices]);
        when(original.getFaceColors()).thenReturn(new short[faces]);
        when(original.getFaceTextures()).thenReturn(new short[faces]);
        when(original.shallowCopy()).thenReturn(copy);
        when(copy.getVerticesCount()).thenReturn(vertices);
        when(copy.getFaceCount()).thenReturn(faces);
        when(copy.getFaceColors()).thenReturn(new short[faces]);
        when(copy.getFaceTextures()).thenReturn(new short[faces]);
        float[][] xyz = new float[3][vertices];
        xyz[0][0] = 32;
        xyz[1][1] = -height;
        xyz[2][0] = -32;
        when(copy.getVerticesX()).thenReturn(xyz[0]);
        when(copy.getVerticesY()).thenReturn(xyz[1]);
        when(copy.getVerticesZ()).thenReturn(xyz[2]);
        doAnswer(call ->
        {
            for (int axis = 0; axis < 3; axis++)
            {
                int scale = call.getArgument(axis);
                for (int i = 0; i < vertices; i++)
                {
                    xyz[axis][i] *= scale / 128f;
                }
            }
            return copy;
        }).when(copy).scale(anyInt(), anyInt(), anyInt());
        doAnswer(call ->
        {
            int offset = call.getArgument(1);
            for (int i = 0; i < vertices; i++)
            {
                xyz[1][i] += offset;
            }
            return copy;
        }).when(copy).translate(eq(0), anyInt(), eq(0));
        when(copy.light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(lit);
        return copy;
    }

    private ModelData assembly(int faces, ModelData... parts)
    {
        ModelData merged = mock(ModelData.class);
        when(client.mergeModels(parts, parts.length)).thenReturn(merged);
        when(merged.getFaceCount()).thenReturn(faces);
        when(merged.light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(lit);
        return merged;
    }

    @Test
    public void acaciasTowerOverNativeSavannahOaksAndStayJoinedAcrossPlanes()
    {
        ModelData trunk = mesh(52425, 47, 79, 173);
        ModelData canopy = mesh(52429, 394, 377, 409);
        ModelData merged = assembly(456, trunk, canopy);
        acaciaEdges(trunk, canopy);
        canopy.getVerticesY()[2] = -168;
        assertNull(Crown.forObject(ObjectID.AVIUM_OAK_1));
        assertSame(lit, build(Crown.ACACIA, client, 1, TreeVisuals.Mode.GPU));
        float oakHeight = 435 * 190 / 128f;
        float acaciaHeight = 240 + 409 * 160 / 128f;
        assertEquals(1.6f * acaciaHeight, -canopy.getVerticesY()[1], EPSILON);
        assertTrue(-canopy.getVerticesY()[1] > 1.8f * oakHeight);
        assertEquals(0, trunk.getVerticesY()[0], EPSILON);
        assertEquals(-1.6f * 173 * 344 / 128, trunk.getVerticesY()[1], EPSILON);
        assertEquals(-1.6f * (240 + 168 * 160 / 128f), canopy.getVerticesY()[2], EPSILON);
        assertTrue(trunk.getVerticesY()[1] < canopy.getVerticesY()[2]);
        assertEquals(1.6f * 32 * 190 / 128, trunk.getVerticesX()[0], EPSILON);
        assertEquals(-1.6f * 32 * 212 / 128, canopy.getVerticesZ()[0], EPSILON);
        for (int i = 0; i < WOOD.length; i++)
        {
            assertEquals(canopy.getVerticesX()[BRANCHES[i]], trunk.getVerticesX()[WOOD[i]], 0);
            assertEquals(canopy.getVerticesY()[BRANCHES[i]], trunk.getVerticesY()[WOOD[i]], 0);
            assertEquals(canopy.getVerticesZ()[BRANCHES[i]], trunk.getVerticesZ()[WOOD[i]], 0);
            assertEquals(-1.6f * (240 + 170 * 160 / 128f), canopy.getVerticesY()[BRANCHES[i]], EPSILON);
        }
        verify(client, never()).loadModelData(1571);
        verify(trunk).recolor((short) 5404, (short) 5537);
        verify(trunk, never()).cloneTextures();
        verify(canopy).cloneTextures();
        verify(canopy).retexture((short) 90, (short) 123);
        verify(merged).light(ModelData.DEFAULT_AMBIENT + 50, ModelData.DEFAULT_CONTRAST + 750,
            -ModelData.DEFAULT_Z, ModelData.DEFAULT_Y, ModelData.DEFAULT_X);
        assertEquals(0, client.loadModelData(52429).getVerticesY()[1], 0);
    }

    @Test
    public void sunbleakPalmsClearIronwoodWithoutStretchingTheirFronds()
    {
        float ironwood = 407 * (1 + Growth.FORKED.extraHeight);
        for (int[] p : new int[][]{
            {ObjectID.PALM_UPDATE01, 58683, 1179, 1570, 521, 146},
            {ObjectID.PALM_UPDATE02, 58684, 1179, 1569, 538, 209},
            {ObjectID.PALM_UPDATE03, 58685, 1182, 1576, 544, 137}})
        {
            ModelData palm = mesh(p[1], p[2], p[3], p[4]);
            palm.getVerticesX()[2] = 115;
            palm.getVerticesY()[2] = -p[5];
            palm.getVerticesZ()[2] = -72;
            assertSame(lit, build(Crown.forObject(p[0]), client, 0, TreeVisuals.Mode.GPU));
            assertTrue(-palm.getVerticesY()[1] > 1.24f * ironwood);
            assertEquals(1.46f * p[4], -palm.getVerticesY()[1], EPSILON);
            assertEquals(1.20f * (p[4] - p[5]), palm.getVerticesY()[2] - palm.getVerticesY()[1], EPSILON);
            assertEquals(1.20f * 115, palm.getVerticesX()[2], EPSILON);
            assertEquals(-1.20f * 72, palm.getVerticesZ()[2], EPSILON);
            assertEquals(32, palm.getVerticesX()[0], EPSILON);
            assertEquals(-32, palm.getVerticesZ()[0], EPSILON);
        }
        verify(client, never()).loadModelData(8040);
    }

    @Test
    public void coconutPalmsKeepAllFruitOnTheTreeAndFailTogether()
    {
        ModelData palm = mesh(8069, 445, 454, 306);
        assertNull(build(Crown.DEAL_PALM_1, client));
        palm = mesh(8069, 445, 454, 306);
        palm.getVerticesY()[2] = -230;
        ModelData fruit = mesh(8075, 72, 120, 230);
        assembly(574, palm, fruit);
        assertSame(lit, build(Crown.DEAL_PALM_1, client));
        assertEquals(-459, palm.getVerticesY()[1], EPSILON);
        assertEquals(palm.getVerticesY()[2], fruit.getVerticesY()[1], EPSILON);
        verify(fruit).recolor((short) 21696, (short) 26506);
    }

    @Test
    public void aChangedAcaciaJointIsRejectedEvenIfFaceCountsAreUnchanged()
    {
        ModelData trunk = mesh(52425, 47, 79, 173);
        ModelData canopy = mesh(52429, 394, 377, 409);
        acaciaEdges(trunk, canopy);
        canopy.getVerticesX()[144] += 1;
        assertNull(build(Crown.ACACIA, client));
        verify(client, never()).mergeModels(any(ModelData[].class), anyInt());
    }

    @Test
    public void growingAllThreePinesPreservesTheirFernsAndRelativeHeights()
    {
        Crown[] pines = {Crown.AUBURN_PINE, Crown.AUBURN_PINE_SHORT, Crown.AUBURN_PINE_HIGH_CROWN};
        for (Crown pine : pines)
        {
            boolean shortPine = pine == Crown.AUBURN_PINE_SHORT;
            float nativeScale = (shortPine ? 96 : 112) / 128f;
            ModelData trunk = mesh(42498, 119, 144, 889);
            ModelData leaves = pine == Crown.AUBURN_PINE_HIGH_CROWN
                ? mesh(42499, 101, 112, 892) : mesh(42501, 126, 144, 892);
            ModelData ferns = shortPine ? mesh(42515, 495, 396, 33) : mesh(42517, 395, 318, 33);
            assembly(144 + leaves.getFaceCount() + ferns.getFaceCount(), trunk, leaves, ferns);
            assertTrue(pine.completeTree());
            assertSame(lit, build(pine, client, 0, TreeVisuals.Mode.GPU));
            assertEquals(1.35f * 889 * nativeScale, -trunk.getVerticesY()[1], EPSILON);
            assertEquals(1.35f * 892 * nativeScale, -leaves.getVerticesY()[1], EPSILON);
            assertEquals(trunk.getVerticesX()[0], leaves.getVerticesX()[0], EPSILON);
            assertEquals(33 * nativeScale, -ferns.getVerticesY()[1], EPSILON);
            assertEquals(32, ferns.getVerticesX()[0], EPSILON);
            verify(leaves).recolor((short) 16677, (short) 13592);
            verify(ferns).recolor((short) 3499, (short) 10409);
        }
    }

    @Test
    public void layeredPinesLeaveTheirNativeGroundCoverAlone()
    {
        ModelData trunk = mesh(42498, 119, 144, 889);
        ModelData leaves = mesh(42501, 126, 144, 892);
        ModelData merged = assembly(288, trunk, leaves);
        when(client.mergeModels(new ModelData[]{trunk, leaves, null}, 2)).thenReturn(merged);
        assertSame(lit, build(Crown.AUBURN_PINE, client));
        verify(client, never()).loadModelData(42517);
    }

    @Test
    public void everyDecorativeRedwoodTowersOverTheGrownMaplesAndMagicTrees()
    {
        float maple = 310 * (1 + Growth.MAPLE.extraHeight);
        float magic = 450 * (1 + Growth.MAGIC.extraHeight);
        Crown[] redwoods = {Crown.REDWOOD_SHORT, Crown.REDWOOD, Crown.REDWOOD_TALL};
        for (int i = 0; i < redwoods.length; i++)
        {
            ModelData copy = mesh(36721, 1887, 2976, 730);
            assertTrue(redwoods[i].completeTree());
            assertSame(lit, build(redwoods[i], client));
            float height = -copy.getVerticesY()[1];
            assertEquals(730 * (180 + 10 * i) / 128f * 1.55f, height, EPSILON);
            assertTrue(height > 2.5f * Math.max(maple, magic));
            assertEquals(1.25f * 32 * 222 / 128, copy.getVerticesX()[0], EPSILON);
            assertEquals(0, copy.getVerticesY()[0], EPSILON);
            verify(copy).light(ModelData.DEFAULT_AMBIENT - 20, ModelData.DEFAULT_CONTRAST + 2500,
                ModelData.DEFAULT_X, ModelData.DEFAULT_Y, ModelData.DEFAULT_Z);
            verify(copy, never()).retexture(anyShort(), anyShort());
        }
    }

    @Test
    public void missingFernsChangedGeometryOrIncompleteMergeNeverProduceAPartialTree()
    {
        ModelData trunk = mesh(42498, 119, 144, 889);
        ModelData leaves = mesh(42501, 126, 144, 892);
        assertNull(build(Crown.AUBURN_PINE, client, 0, TreeVisuals.Mode.GPU));
        ModelData ferns = mesh(42517, 395, 318, 33);
        ModelData merged = assembly(605, trunk, leaves, ferns);
        assertNull(build(Crown.AUBURN_PINE, client, 0, TreeVisuals.Mode.GPU));
        verify(merged, never()).light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
        mesh(36721, 1886, 2976, 730);
        assertNull(build(Crown.REDWOOD, client));
    }

    @Test
    public void sceneryIsSelectedByItsOwnPositionAndKeepsItsNativePaletteInAutumn()
    {
        GameObject object = mock(GameObject.class);
        when(object.getWorldLocation()).thenReturn(new WorldPoint(1609, 3054, 0));
        assertTrue(Crown.ACACIA.appliesTo(object));
        assertFalse(Crown.REDWOOD.appliesTo(object));
        when(object.getWorldLocation()).thenReturn(new WorldPoint(1388, 2958, 0));
        assertFalse(Crown.ACACIA.appliesTo(object));
        when(object.getWorldLocation()).thenReturn(new WorldPoint(1451, 3318, 0));
        assertTrue(Crown.AUBURN_PINE.appliesTo(object));
        assertTrue(Crown.REDWOOD_SHORT.appliesTo(object));
        when(object.getWorldLocation()).thenReturn(new WorldPoint(1640, 3288, 0));
        assertFalse(Crown.AUBURN_PINE.appliesTo(object));
        when(object.getWorldLocation()).thenReturn(new WorldPoint(1451, 3318, 1));
        assertFalse(Crown.REDWOOD_SHORT.appliesTo(object));
        for (int id : new int[]{ObjectID.AVIUM_OAK_1, ObjectID.AVIUM_ACACIA_1,
            ObjectID.TREE_PINE_BRACKENTOP01, ObjectID.TREE_REDWOOD_DEFAULT01})
        {
            when(object.getId()).thenReturn(id);
            assertSame(Autumn.NONE, Autumn.forTree(object));
        }
    }
}
