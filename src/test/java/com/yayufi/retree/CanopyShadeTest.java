package com.yayufi.retree;

import java.util.Arrays;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class CanopyShadeTest
{
    private final Client client = mock(Client.class);
    private final ModelData tree = mock(ModelData.class);
    private final ModelData source = mock(ModelData.class);
    private final ModelData shade = mock(ModelData.class, RETURNS_SELF);
    private final float[] y = new float[37];
    private final short[] textures = new short[48];

    @Before
    public void setUp()
    {
        // A synthetic crown above a wooden trunk. The last face represents
        // stars outside the crown and must not extend the fitted shade.
        when(tree.getVerticesCount()).thenReturn(7);
        when(tree.getFaceCount()).thenReturn(4);
        when(tree.getVerticesX()).thenReturn(new float[]{0, -90, 90, 0, 0, 0, 0});
        when(tree.getVerticesY()).thenReturn(new float[]{-500, -200, -200, -200, -200, 0, -750});
        when(tree.getVerticesZ()).thenReturn(new float[]{0, 0, 0, 100, -100, 0, 0});
        when(tree.getFaceIndices1()).thenReturn(new int[]{0, 0, 1, 6});
        when(tree.getFaceIndices2()).thenReturn(new int[]{1, 2, 5, 1});
        when(tree.getFaceIndices3()).thenReturn(new int[]{3, 4, 3, 3});
        when(tree.getFaceTextures()).thenReturn(new short[]{8, 8, -1, 34});
        when(client.loadModelData(8040)).thenReturn(source);
        when(source.shallowCopy()).thenReturn(shade);
        when(source.getVerticesCount()).thenReturn(37);
        when(source.getFaceCount()).thenReturn(48);
        when(source.getFaceColors()).thenReturn(new short[48]);
        when(source.getFaceTextures()).thenReturn(new short[48]);
        when(shade.getVerticesCount()).thenReturn(37);
        when(shade.getFaceCount()).thenReturn(48);
        when(shade.getVerticesX()).thenReturn(new float[37]);
        when(shade.getVerticesZ()).thenReturn(new float[37]);
        Arrays.fill(y, 0, 12, -171);
        Arrays.fill(y, 12, 25, -406);
        Arrays.fill(y, 25, 37, -216);
        y[16] = -464;
        when(shade.getVerticesY()).thenReturn(y);
        Arrays.fill(textures, (short) 8);
        short[] colors = new short[48];
        Arrays.fill(colors, (short) 127);
        when(shade.getFaceTextures()).thenReturn(textures);
        when(shade.getFaceColors()).thenReturn(colors);
        for (int offset = 0; offset < 3; offset++)
        {
            int[] indices = new int[48];
            for (int i = 0; i < indices.length; i++)
            {
                indices[i] = (i + offset) % 37;
            }
            if (offset == 0)
            {
                when(shade.getFaceIndices1()).thenReturn(indices);
            }
            else if (offset == 1)
            {
                when(shade.getFaceIndices2()).thenReturn(indices);
            }
            else
            {
                when(shade.getFaceIndices3()).thenReturn(indices);
            }
        }
    }

    @Test
    public void drapedWillowsAndSpiritTreesKeepTheirOpenCrowns()
    {
        for (int id : new int[]{5528, 5530, 8110, 32107})
        {
            assertNull(CanopyShade.create(client, id, tree));
        }
        verifyNoInteractions(client);
    }

    @Test
    public void yewsNeverBridgeTheGapsBetweenTheirSeparateBoughs()
    {
        for (short[] leaves : new short[][]{{8, 60, -1, -1}, {90, 89, -1, -1}})
        {
            when(tree.getFaceTextures()).thenReturn(leaves);
            for (int id : new int[]{8157, 8143, 58699, 37895})
            {
                assertNull("Solid interior on yew " + id, CanopyShade.create(client, id, tree));
            }
        }
        verifyNoInteractions(client);
    }

    @Test
    public void roundAndFarmedWillowsKeepTheLowerThirdOpen()
    {
        float[] original = y.clone();
        when(tree.getFaceTextures()).thenReturn(new short[]{30, 30, -1, -1});
        for (int id : new int[]{8131, 8137})
        {
            System.arraycopy(original, 0, y, 0, y.length);
            assertSame(shade, CanopyShade.create(client, id, tree));
            for (float pos : y)
            {
                assertTrue("Draped tips " + id, pos < -300 && pos > -500);
            }
            assertTrue(y[16] < -490);
            assertTrue(y[0] > -360);
        }
    }

    @Test
    public void mapleInnerLeavesUseTiledAutumnTextureAndLeaveTheOuterFoliageUntouched()
    {
        when(tree.getFaceTextures()).thenReturn(new short[]{33, 33, -1, -1});
        float[] original = tree.getVerticesY().clone();
        assertSame(shade, CanopyShade.create(client, 8023, tree));
        verify(shade, never()).cloneColors();
        verify(shade).cloneTextures();
        verify(shade, never()).recolor(anyShort(), anyShort());
        verify(shade).retexture((short) 8, (short) 214);
        verify(source, never()).retexture(anyShort(), anyShort());
        assertArrayEquals(new short[]{33, 33, -1, -1}, tree.getFaceTextures());
        assertArrayEquals(original, tree.getVerticesY(), 0);
        assertTrue(y[0] > -270 && y[0] < -200);
        assertTrue(y[16] > -500 && y[16] < -490);
    }

    @Test
    public void plantedMapleUsesTheSameInnerLeafTexture()
    {
        when(tree.getFaceTextures()).thenReturn(new short[]{33, 33, -1, -1});
        assertSame(shade, CanopyShade.create(client, 8028, tree));
        verify(shade).retexture((short) 8, (short) 214);
        verify(shade, never()).recolor(anyShort(), anyShort());
    }

    @Test
    public void shadeFollowsAutumnSideTextureAndIgnoresTiledTop()
    {
        when(tree.getFaceTextures()).thenReturn(new short[]{211, 212, -1, -1});
        assertSame(shade, CanopyShade.create(client, 1571, tree));
        verify(shade).retexture((short) 8, (short) 212);
        verify(shade, never()).recolor(anyShort(), anyShort());
    }

    @Test
    public void everyShadedFamilyKeepsLeafDetailOnTheInside()
    {
        float[] original = y.clone();
        for (int[] sample : new int[][]{
            {1637, 8, 89}, {1570, 8, 89}, {1571, 8, 89}, {1637, 90, 89},
            {1570, 213, 214}, {1571, 33, 214}, {1571, 127, 128}, {8043, 8, 60}, {33240, 8, 60},
            {8900, 8, 60}, {58626, 194, 195}, {1667, 8, 60}, {1611, 8, 60},
            {3944, 30, 60}, {8131, 30, 60}, {8137, 30, 60}, {7978, 8, 60},
            {7987, 8, 60}, {56629, 8, 60}, {61089, 209, 210}, {58681, 8, 60}})
        {
            System.arraycopy(original, 0, y, 0, y.length);
            clearInvocations(shade);
            short side = (short) sample[1];
            when(tree.getFaceTextures()).thenReturn(new short[]{side, side, -1, 34});
            assertSame("Tree " + sample[0], shade, CanopyShade.create(client, sample[0], tree));
            verify(shade).retexture((short) 8, (short) sample[2]);
            verify(shade, never()).retexture(anyShort(), eq((short) -1));
            verify(shade, never()).recolor(anyShort(), anyShort());
        }
        verify(tree, never()).retexture(anyShort(), anyShort());
        verify(source, never()).retexture(anyShort(), anyShort());
    }

    @Test
    public void sparkleGeometryAndTrunksStayOutsideTheMeasuredLeaves()
    {
        assertSame(shade, CanopyShade.create(client, 7978, tree));
        assertTrue(y[16] > -500 && y[16] < -490);
        assertTrue(y[0] < -250);
    }

    @Test
    public void fruitOpenCrownsAndUnknownMaterialsNeverRequestTheExtraMesh()
    {
        for (int id : new int[]{7921, 7935, 8069, 33229, 58699, 37872, 58643, 58661, -1})
        {
            assertNull(CanopyShade.create(client, id, tree));
        }
        when(tree.getFaceTextures()).thenReturn(new short[]{8, 1234, -1, -1});
        assertNull(CanopyShade.create(client, 1571, tree));
        when(tree.getFaceTextures()).thenReturn(new short[]{8, 194, -1, -1});
        assertNull(CanopyShade.create(client, 1571, tree));
        verifyNoInteractions(client);
    }

    @Test
    public void changedOrTranslucentInnerModelIsRejected()
    {
        byte[] alpha = new byte[48];
        alpha[42] = 100;
        when(shade.getFaceTransparencies()).thenReturn(alpha);
        assertNull(CanopyShade.create(client, 1571, tree));
        alpha[42] = 0;
        textures[2] = 60;
        assertNull(CanopyShade.create(client, 1571, tree));
        textures[2] = 8;
        y[16] = -333;
        assertNull(CanopyShade.create(client, 1571, tree));
        verify(shade, never()).retexture(anyShort(), anyShort());
    }

    @Test
    public void sourceMaterialBuffersMustBeDetached()
    {
        when(source.getFaceTextures()).thenReturn(textures);
        assertNull(CanopyShade.create(client, 1637, tree));
        verify(shade, never()).retexture(anyShort(), anyShort());
    }

    @Test
    public void farmMergePreservesNativePartOrderAndRetriesWithoutAnIncompleteShade()
    {
        ModelData soil = mock(ModelData.class);
        when(soil.getFaceCount()).thenReturn(2);
        ModelData merged = mock(ModelData.class);
        ModelData[] parts = {tree, soil, shade};
        when(client.mergeModels(parts, 3)).thenReturn(merged);
        when(merged.getFaceCount()).thenReturn(54, 52);
        when(client.mergeModels(parts, 2)).thenReturn(tree);
        assertSame(merged, TreeModel.mergeWithShade(client, parts, 2));
        verify(client, never()).mergeModels(parts, 2);
        assertSame(tree, TreeModel.mergeWithShade(client, parts, 2));
        verify(client).mergeModels(parts, 2);
        assertArrayEquals(new ModelData[]{tree, soil, shade}, parts);
    }

    @Test
    public void onlyGpuLoadsInnerLeavesAndAFailedMergeKeepsTheTree()
    {
        ModelData base = mock(ModelData.class);
        when(client.loadModelData(1571)).thenReturn(base);
        when(base.getVerticesCount()).thenReturn(7);
        when(base.getFaceCount()).thenReturn(4);
        when(base.shallowCopy()).thenReturn(tree);
        when(tree.cloneVertices()).thenReturn(tree);
        Model lit = mock(Model.class);
        when(tree.light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(lit);
        TreeModel model = TreeModel.tree(1571, 7, 4, (data, count) -> true);
        assertSame(lit, model.light(model.assemble(client, Autumn.NONE, TreeVisuals.Mode.LAYERED), 0));
        assertSame(lit, model.light(model.assemble(client, Autumn.NONE, TreeVisuals.Mode.HD), 0));
        verify(client, never()).loadModelData(8040);
        assertSame(lit, model.light(model.assemble(client, Autumn.NONE, TreeVisuals.Mode.GPU), 0));
        verify(client).mergeModels(new ModelData[]{tree, shade}, 2);
        verify(shade, never()).light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
    }
}
