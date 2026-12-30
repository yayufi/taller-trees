package com.yayufi.retree;

import java.util.Arrays;
import net.runelite.api.Client;
import net.runelite.api.ModelData;
import org.junit.Test;

import static net.runelite.api.gameval.ObjectID.*;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class FarmCanopyTest
{
    private final Client client = mock(Client.class);

    private ModelData mesh(int id, int vertices, int faces)
    {
        ModelData source = mock(ModelData.class);
        ModelData data = mock(ModelData.class, RETURNS_SELF);
        when(client.loadModelData(id)).thenReturn(source);
        when(source.getVerticesCount()).thenReturn(vertices);
        when(source.getFaceCount()).thenReturn(faces);
        when(source.shallowCopy()).thenReturn(data);
        when(data.getVerticesX()).thenReturn(new float[vertices]);
        when(data.getVerticesZ()).thenReturn(new float[vertices]);
        float[] y = new float[vertices];
        y[0] = vertices == 4 ? 0 : -400;
        when(data.getVerticesY()).thenReturn(y);
        return data;
    }

    @Test
    public void matureTreesEnlargeEvenlyWithoutScalingThePatch()
    {
        ModelData soil = mesh(7768, 4, 2);
        for (int[] form : new int[][]{
            {WILLOW_TREE_FULLYGROWN_1, 8137, 206, 291, 160},
            {YEW_TREE_FULLYGROWN_1, 8143, 198, 320, 161},
            {MAGIC_TREE_FULLYGROWN_1, 7987, 314, 537, 154}})
        {
            ModelData data = mesh(form[1], form[2], form[3]);
            FarmModel.forForm(FARMING_TREE_PATCH_1, form[0]).build(client, 0, TreeVisuals.Mode.GPU);
            verify(data).scale(form[4], form[4], form[4]);
        }
        verify(soil, never()).scale(anyInt(), anyInt(), anyInt());
    }

    @Test
    public void theWhiteTreeGrowsWithItsFruitAndYoungTreesStayNative()
    {
        for (int n = 0; n <= 4; n++)
        {
            ModelData[] parts = {mesh(9221, 590, 1088), mesh(9216, 315, 252), n == 0 ? null
                : mesh(9210 + n, 43 * n, 62 * n)};
            for (int i = 0; i < (n == 0 ? 2 : 3); i++)
            {
                short[] colors = new short[parts[i].getVerticesX().length * 2];
                when(client.loadModelData(i == 0 ? 9221 : i == 1 ? 9216 : 9210 + n).getFaceColors()).thenReturn(colors.clone());
                when(parts[i].getFaceColors()).thenReturn(colors);
            }
            FarmModel.forForm(GARDEN_WHITE_TREE_PATCH, GARDEN_WHITE_TREE_FULLYGROWN + n)
                .build(client, 0, TreeVisuals.Mode.GPU);
            for (ModelData part : parts)
            {
                if (part != null)
                {
                    verify(part).scale(154, 154, 154);
                    verify(part).recolor((short) 21712, (short) 2167);
                }
            }
            verify(client).mergeModels(any(ModelData[].class), eq(n == 0 ? 2 : 3));
            clearInvocations(client);
        }
        assertNull(FarmModel.forForm(GARDEN_WHITE_TREE_PATCH, GARDEN_WHITE_TREE_SEEDLING));
        assertNull(FarmModel.forForm(GARDEN_WHITE_TREE_PATCH, GARDEN_WHITE_TREE_DEAD));
        assertNull(FarmModel.forForm(FARMING_TREE_PATCH_1, GARDEN_WHITE_TREE_FULLYGROWN));
    }

    @Test
    public void onlyLayeredFarmTreesNeedTheirLeavesSorted()
    {
        assertTrue(FarmModel.forForm(FARMING_TREE_PATCH_1, MAPLE_TREE_FULLYGROWN_1).needsLeafSorting());
        assertTrue(FarmModel.forForm(FARMING_TREE_PATCH_1, OAK_TREE_FULLYGROWN_1).needsLeafSorting());
        assertTrue(FarmModel.forForm(FARMING_HARDWOOD_TREE_PATCH_1, IRONWOOD_TREE_FULLYGROWN).needsLeafSorting());
        assertFalse(FarmModel.forForm(FARMING_TREE_PATCH_1, YEW_TREE_FULLYGROWN_1).needsLeafSorting());
        assertFalse(FarmModel.forForm(GARDEN_WHITE_TREE_PATCH, GARDEN_WHITE_TREE_FULLYGROWN).needsLeafSorting());
    }

    @Test
    public void matureCoconutsStayAlignedThroughAllSixHarvestStages()
    {
        ModelData soil = mesh(7767, 4, 2);
        for (int n = 0; n <= 6; n++)
        {
            ModelData trunk = mesh(8069, 445, 454);
            when(client.loadModelData(8069).getFaceColors()).thenReturn(new short[454]);
            when(trunk.getFaceColors()).thenReturn(new short[454]);
            trunk.getVerticesY()[0] = -306;
            trunk.getVerticesY()[1] = -190 - n;
            trunk.getVerticesY()[2] = -1;
            ModelData fruit = n == 0 ? null : mesh(8069 + n, 12 * n, 20 * n);
            if (fruit != null)
            {
                fruit.getVerticesY()[0] = -190 - n;
            }
            FarmModel palm = FarmModel.forForm(FARMING_FRUIT_TREE_PATCH_1, PALM_TREE_FULLYGROWN + n);
            palm.build(client, 0, TreeVisuals.Mode.GPU);
            assertEquals(-459, trunk.getVerticesY()[0], .001f);
            assertEquals(0, trunk.getVerticesY()[2], 0);
            if (fruit != null)
            {
                assertEquals(trunk.getVerticesY()[1], fruit.getVerticesY()[0], .001f);
            }
            if (n == 6)
            {
                assertSame(palm, FarmModel.forForm(FARMING_FRUIT_TREE_PATCH_1, PALM_TREE_CLAIM_XP));
            }
        }
        verify(soil, never()).scale(anyInt(), anyInt(), anyInt());
        assertNull(FarmModel.forForm(FARMING_FRUIT_TREE_PATCH_1, PALM_TREE_SEEDLING));
        assertNull(FarmModel.forForm(FARMING_FRUIT_TREE_PATCH_1, PALM_TREE_STUMP));
    }

    @Test
    public void narrowOakKeepsNativeTopSizingBeforeTheSharedEnlargement()
    {
        ModelData trunk = mesh(8041, 116, 203);
        ModelData leaves = mesh(8043, 84, 84);
        mesh(7768, 4, 2);
        FarmModel.forForm(FARMING_TREE_PATCH_6, OAK_TREE_FULLYGROWN_1).build(client, 0, TreeVisuals.Mode.GPU);
        verify(trunk).scale(154, 154, 154);
        var order = inOrder(leaves);
        order.verify(leaves).scale(96, 112, 96);
        order.verify(leaves).scale(154, 154, 154);
    }

    @Test
    public void plantedYewKeepsTextureAspectAndRejectsSharedWood()
    {
        ModelData data = mesh(8143, 198, 320);
        when(data.getVerticesCount()).thenReturn(198);
        when(data.getFaceCount()).thenReturn(71);
        int[] v = new int[71];
        Arrays.setAll(v, i -> i);
        when(data.getFaceIndices1()).thenReturn(v);
        when(data.getFaceIndices2()).thenReturn(v);
        when(data.getFaceIndices3()).thenReturn(v);
        short[] leaves = new short[71];
        Arrays.fill(leaves, (short) 8);
        when(data.getFaceTextures()).thenReturn(leaves);
        float[] x = data.getVerticesX(), y = data.getVerticesY();
        x[0] = 50;
        y[1] = -280;
        leaves[4] = -1;
        float[] before = y.clone();
        Canopy.yew(data, 0, 12);
        assertArrayEquals(before, y, 0);
        leaves[4] = 8;
        Canopy.yew(data, 0, 12);
        assertEquals(50 * 1.18f, x[0] - x[1], .001f);
        assertEquals(-120 * 1.18f, y[0] - y[1], .001f);
        assertEquals(0, y[71], 0);
    }
}
