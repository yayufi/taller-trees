package com.yayufi.retree;

import java.util.Arrays;
import net.runelite.api.ModelData;
import net.runelite.api.gameval.ObjectID;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class FoliageTest
{
    private final ModelData data = mock(ModelData.class);
    private final float[] x = {30, -71, 15, 100, -9, 15};
    private final float[] y = {-151, -179, -273, 0, -155, -163};
    private final float[] z = {-81, 12, 27, 0, -14, -12};

    private void setupMesh(int leaves)
    {
        when(data.getVerticesX()).thenReturn(x);
        when(data.getVerticesY()).thenReturn(y);
        when(data.getVerticesZ()).thenReturn(z);
        int[] a = new int[leaves + 1];
        int[] b = new int[leaves + 1];
        int[] c = new int[leaves + 1];
        Arrays.fill(b, 1);
        Arrays.fill(c, 2);
        a[leaves] = 3;
        b[leaves] = 4;
        c[leaves] = 5;
        when(data.getFaceCount()).thenReturn(leaves + 1);
        when(data.getFaceIndices1()).thenReturn(a);
        when(data.getFaceIndices2()).thenReturn(b);
        when(data.getFaceIndices3()).thenReturn(c);
        if (leaves == 42)
        {
            short[] textures = new short[leaves + 1];
            Arrays.fill(textures, (short) 8);
            textures[leaves] = -1;
            when(data.getFaceTextures()).thenReturn(textures);
        }
        else
        {
            short[] colors = new short[leaves + 1];
            short[] greens = {12818, 12942, 13964, 14858};
            for (int i = 0; i < leaves; i++)
            {
                colors[i] = greens[i % greens.length];
            }
            colors[leaves] = 5000;
            when(data.getFaceColors()).thenReturn(colors);
        }
    }

    private void assertNoWoodInCopy()
    {
        for (float[] axis : new float[][]{x, y, z})
        {
            assertEquals(axis[3], axis[4], 0);
            assertEquals(axis[3], axis[5], 0);
        }
        assertTrue(x[0] > 30 && x[1] < -71);
        assertTrue(z[0] < -81 && z[2] > 27);
        assertTrue(y[0] < -151);
    }

    @Test
    public void houseAndRegularTreesOnlyAddLeaves()
    {
        setupMesh(42);
        short[] textures = data.getFaceTextures().clone();
        assertTrue(Foliage.SPIRIT.shape(data, x.length));
        assertNoWoodInCopy();
        assertEquals(-273 * 1.32, y[2], .01);
        assertEquals(28 * 1.30f, y[0] - y[1], .001f);
        assertEquals(101 * 1.30f, x[0] - x[1], .001f);
        assertEquals(-93 * 1.30f, z[0] - z[1], .001f);
        assertArrayEquals(textures, data.getFaceTextures());
    }

    @Test
    public void prifKeepsAllFourLeafColorsAndAddsNoTrunkOrGrass()
    {
        setupMesh(444);
        short[] colors = data.getFaceColors().clone();
        assertTrue(Foliage.PRIF_SPIRIT.shape(data, x.length));
        assertNoWoodInCopy();
        assertEquals(-273 * 1.23, y[2], .01);
        assertArrayEquals(colors, data.getFaceColors());
    }

    @Test
    public void mangroveKeepsLeafDirectionsAndOnlyAddsTheUpperCrown()
    {
        setupMesh(22);
        y[0] = -224;
        y[1] = -245;
        short[] textures = new short[23];
        Arrays.fill(textures, 0, 12, (short) 8);
        Arrays.fill(textures, 12, 18, (short) 60);
        Arrays.fill(textures, 18, 23, (short) -1);
        short[] colors = data.getFaceColors();
        Arrays.fill(colors, 18, 22, (short) 127);
        when(data.getFaceTextures()).thenReturn(textures);
        // The final face represents a separate lower spray of leaves.
        textures[22] = 8;
        assertFalse(Foliage.MANGROVE.shape(data, x.length));
        assertTrue(Foliage.TALL_MANGROVE.shape(data, x.length));
        assertNoWoodInCopy();
        assertEquals((30 + 71) * 1.30f, x[0] - x[1], .001f);
        assertEquals((-224 + 245) * 1.30f, y[0] - y[1], .001f);
        assertEquals((-81 - 12) * 1.30f, z[0] - z[1], .001f);
    }

    @Test
    public void changedMaterialsInvalidIndicesOrSharedWoodFailBeforeReshaping()
    {
        setupMesh(42);
        float[] beforeX = x.clone();
        float[] beforeY = y.clone();
        float[] beforeZ = z.clone();
        data.getFaceTextures()[12] = 3;
        assertFalse(Foliage.SPIRIT.shape(data, x.length));
        data.getFaceTextures()[12] = 8;
        data.getFaceIndices3()[5] = x.length;
        assertFalse(Foliage.SPIRIT.shape(data, x.length));
        data.getFaceIndices3()[5] = 2;
        data.getFaceIndices1()[42] = 0;
        assertFalse(Foliage.SPIRIT.shape(data, x.length));
        assertArrayEquals(beforeX, x, 0);
        assertArrayEquals(beforeY, y, 0);
        assertArrayEquals(beforeZ, z, 0);
    }

    @Test
    public void onlyUnadornedHouseTreesReceiveFoliageWithOrWithoutTheRing()
    {
        assertSame(Crown.HOUSE_SPIRIT, Crown.forObject(ObjectID.POH_SPIRIT_TREE));
        assertSame(Crown.HOUSE_SPIRIT, Crown.forObject(ObjectID.POH_SPIRIT_RING));
        assertNull(Crown.forObject(ObjectID.XMAS20_POH_SPIRIT_TREE));
        assertNull(Crown.forObject(ObjectID.XMAS20_POH_SPIRIT_RING));
        assertNull(Crown.forObject(ObjectID.LEAGUE_5_POH_SPIRIT_TREE));
        assertNull(Crown.forObject(ObjectID.LEAGUE_5_POH_SPIRIT_RING));
        assertNull(Crown.forObject(ObjectID.POH_FAIRY_RING));
        assertNull(Crown.forObject(ObjectID.POG_SPIRIT_TREE_ALIVE_STATIC));
    }

    @Test
    public void noDecorationOnAnimatedEldersOrDeadQuestTrees()
    {
        assertFalse(SpiritTrees.hasForms(ObjectID.ENT));
        assertFalse(SpiritTrees.hasForms(ObjectID.STRONGHOLD_ENT));
        assertNull(Crown.forObject(ObjectID.SPIRITTREE_BIG_1OP));
        assertNull(Crown.forObject(ObjectID.SPIRITTREE_BIG_2OPS));
        assertNull(Crown.forObject(ObjectID.SPIRITTREE_BIG_2OPS_ORBS));
        assertNull(Crown.forObject(ObjectID.POG_SPIRIT_TREE_DEAD));
        assertNull(Crown.forObject(ObjectID.POG_SPIRIT_TREE_ANIM));
    }
}
