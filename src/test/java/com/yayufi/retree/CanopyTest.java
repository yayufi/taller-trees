package com.yayufi.retree;

import java.util.Arrays;
import net.runelite.api.Client;
import net.runelite.api.ModelData;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class CanopyTest
{
    private final ModelData data = mock(ModelData.class);
    private final float[] x = new float[309];
    private final float[] y = new float[309];
    private final float[] z = new float[309];

    private void mesh(int first, int count, short[] textures)
    {
        int[] a = new int[textures.length];
        int[] b = new int[textures.length];
        int[] c = new int[textures.length];
        for (int i = 0; i < count; i++)
        {
            a[i] = first + i;
            b[i] = first + (i + 1) % count;
            c[i] = first + (i + 2) % count;
        }
        when(data.getVerticesCount()).thenReturn(x.length);
        when(data.getVerticesX()).thenReturn(x);
        when(data.getVerticesY()).thenReturn(y);
        when(data.getVerticesZ()).thenReturn(z);
        when(data.getFaceCount()).thenReturn(textures.length);
        when(data.getFaceIndices1()).thenReturn(a);
        when(data.getFaceIndices2()).thenReturn(b);
        when(data.getFaceIndices3()).thenReturn(c);
        when(data.getFaceTextures()).thenReturn(textures);
    }

    @Test
    public void ordinaryTreesAndOaksKeepTheShapeOfEveryLeafLayer()
    {
        checkCrown(1570, 63, 27, 134, 290);
        checkCrown(1571, 63, 37, 117, 435);
        checkCrown(1637, 7, 48, 160, 372);
    }

    private void checkCrown(int id, int first, int count, int bottom, int top)
    {
        short[] leaves = new short[count];
        Arrays.fill(leaves, (short) 8);
        mesh(first, count, leaves.clone());
        Arrays.fill(y, 0);
        for (int i = first; i < first + count; i++)
        {
            x[i] = i - 80;
            z[i] = 120 - i;
            y[i] = -bottom - (top - bottom) * (i - first) / (float) (count - 1);
        }
        float[] original = y.clone();
        assertTrue(Growth.CLASSIC.shape(data, x.length));
        Canopy.fill(id, data);
        for (int i = first; i < first + count; i++)
        {
            assertEquals((i - 80) * 1.47f, x[i], .001f);
            assertEquals((120 - i) * 1.47f, z[i], .001f);
            assertEquals(original[i] * 1.47f - top * .21f, y[i], .001f);
        }
        assertEquals(0, y[0], 0);
        assertArrayEquals(leaves, data.getFaceTextures());
    }

    @Test
    public void leafLayersKeepNativeOverlapsFromFringeToTip()
    {
        checkEdges(8023, Growth.MAPLE, 136, 310, 1.50f);
        checkEdges(8131, Growth.ROUND_WILLOW, 130, 323, 1.40f);
        checkEdges(1667, Growth.EVERGREEN, 45, 384, 1.39f);
        checkEdges(1614, Growth.TALL_EVERGREEN, 64, 558, 1.18f);
        checkEdges(3944, Growth.TALL_EVERGREEN, 76, 595, 1.18f);
        checkEdges(58626, Growth.FORKED, 180, 453, 1.35f);
        checkEdges(56628, Growth.FLAT, 278, 423, 1.28f);
        checkEdges(61092, Growth.DARK, 192, 446, 1.16f);
    }

    private void checkEdges(int id, Growth growth, int bottom, int top, float scale)
    {
        mesh(0, 3, new short[]{8, 8, 8});
        Arrays.fill(y, 0);
        y[0] = -bottom;
        y[1] = -top;
        y[2] = -(bottom + top) / 2f;
        x[0] = 20;
        x[1] = -23;
        z[1] = -45;
        z[2] = 30;
        assertTrue(growth.shape(data, x.length));
        Canopy.fill(id, data);
        assertEquals((top - bottom) * scale, y[0] - y[1], .001f);
        assertEquals((top - bottom) * scale / 2, y[0] - y[2], .001f);
        assertEquals(43 * scale, x[0] - x[1], .001f);
        assertEquals(75 * scale, z[2] - z[1], .001f);
        assertEquals(0, y[3], 0);
    }

    @Test
    public void aSharedWoodVertexOrInvalidFaceSkipsThePass()
    {
        short[] leaves = new short[72];
        Arrays.fill(leaves, (short) 8);
        mesh(61, 71, leaves);
        data.getFaceIndices1()[71] = 61;
        leaves[71] = -1;
        y[61] = -460;
        y[62] = -310;
        float[] original = y.clone();
        Canopy.fill(8157, data);
        assertArrayEquals(original, y, 0);
        leaves[71] = 8;
        data.getFaceIndices3()[71] = x.length;
        Canopy.fill(8157, data);
        assertArrayEquals(original, y, 0);
        when(data.getFaceTextures()).thenReturn(new short[1]);
        Canopy.fill(8157, data);
        assertArrayEquals(original, y, 0);
    }

    @Test
    public void drapedWillowGrowsEachSkirtAndItsLimbByTheSameFactor()
    {
        short[] leaves = new short[58];
        Arrays.fill(leaves, (short) 30);
        mesh(65, 58, leaves);
        Arrays.fill(x, 84, 97, 100);
        Arrays.fill(y, 84, 97, -100);
        y[65] = -308;
        y[84] = -262;
        y[123] = -231;
        assertTrue(Growth.DRAPED.shape(data, x.length));
        Canopy.fill(5528, data);
        assertEquals(x[84], x[85], .001f);
        assertEquals(130, x[84], .001f);
        assertEquals(-162 * 1.30f, y[84] - y[85], .001f);
        assertEquals(-308 * 1.30f, y[65], .001f);
        assertEquals(-231 * 1.30f, y[123], .001f);
        for (short texture : leaves)
        {
            assertEquals(30, texture);
        }
    }

    @Test
    public void forkedWillowLeavesTheRearBranchAboveAndBeyondTheLeaves()
    {
        short[] leaves = new short[57];
        Arrays.fill(leaves, (short) 30);
        mesh(0, 57, leaves);
        for (int[] indices : new int[][]{data.getFaceIndices1(), data.getFaceIndices2(), data.getFaceIndices3()})
        {
            for (int i = 0; i < indices.length; i++)
            {
                int local = indices[i];
                indices[i] = local < 19 ? local : local < 38 ? local + 89 : local + 92;
            }
        }
        y[125] = -288;
        z[117] = 70;
        y[128] = -305;
        z[128] = 97;
        z[127] = 126;
        z[130] = -92;
        assertTrue(Growth.DRAPED.shape(data, x.length));
        Canopy.fill(5530, data);
        assertEquals(17 * 1.30f, y[125] - y[128], .001f);
        assertEquals(27 * 1.30f, z[128] - z[117], .001f);
        assertEquals(56 * 1.30f, z[127] - z[117], .001f);
        assertEquals(-92 * 1.30f, z[130], .001f);
    }

    @Test
    public void yewClustersOverlapWithoutFlatteningTheTreetop()
    {
        short[] leaves = new short[71];
        Arrays.fill(leaves, (short) 8);
        mesh(61, 71, leaves);
        Arrays.fill(y, 61, 94, -290);
        Arrays.fill(y, 94, 121, -450);
        Arrays.fill(y, 121, 132, -575);
        y[121] = -705;
        y[122] = -670;
        Canopy.fill(8157, data);
        assertEquals(-705, y[121], .001f);
        assertTrue(y[122] > y[121]);
        assertTrue(y[123] > -575);
        assertTrue(y[61] < -290);
        assertEquals(0, y[60], 0);
        assertEquals(0, y[132], 0);
    }

    @Test
    public void magicKeepsStarsAndTheLeafFringeOnItsOwnCopy()
    {
        Client client = mock(Client.class);
        ModelData source = mock(ModelData.class);
        short[] textures = new short[537];
        Arrays.fill(textures, 0, 25, (short) 8);
        Arrays.fill(textures, 25, 537, (short) 34);
        mesh(25, 25, textures.clone());
        Arrays.fill(y, 25, 38, -350);
        Arrays.fill(y, 38, 50, -201);
        y[5] = -450;
        when(client.loadModelData(7978)).thenReturn(source);
        when(source.getVerticesCount()).thenReturn(309);
        when(source.getFaceCount()).thenReturn(537);
        when(source.shallowCopy()).thenReturn(data);
        when(source.getFaceTextures()).thenReturn(textures);
        when(data.cloneVertices()).thenReturn(data);
        when(data.cloneTextures()).thenReturn(data);
        TreeModel model = TreeModel.tree(7978, 309, 537, Growth.MAGIC);
        assertSame(data, model.detached(client, Autumn.NONE));
        verify(data).cloneTextures();
        assertEquals(60, data.getFaceTextures()[0]);
        assertEquals(8, data.getFaceTextures()[13]);
        assertEquals(34, data.getFaceTextures()[25]);
        assertEquals(149 * 1.40f, y[38] - y[25], .001f);
        assertEquals(8, textures[0]);
        when(data.getFaceTextures()).thenReturn(textures);
        assertNull(model.detached(client, Autumn.NONE));
        assertEquals(8, textures[0]);
    }
}
