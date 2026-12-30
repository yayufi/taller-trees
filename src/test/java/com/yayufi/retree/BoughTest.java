package com.yayufi.retree;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.gameval.ObjectID;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// Maples keep their trunk and get new boughs.
public class BoughTest
{
    private static final int LEAVES = 49;
    private static final Bough CROWN = new Bough(-35, 20, 200, 690, 192, 1);
    private static final Bough SIDE = new Bough(135, 125, 170, 580, 190, 1);

    // Leaves first, then wood up to 363 units high, as in the game's model.
    private static ModelData trunk()
    {
        float[] x = new float[265], y = new float[265], z = new float[265];
        for (int i = 0; i < 265; i++)
        {
            x[i] = i < LEAVES ? i : 20;
            z[i] = i < LEAVES ? -i : -20;
            y[i] = i < LEAVES ? -300 : -363 * (i - LEAVES) / 215f;
        }
        return mesh(x, y, z, LEAVES, 448, 33);
    }

    private static ModelData leaves(int vertices, int faces)
    {
        float[] y = new float[vertices];
        Arrays.fill(y, -300);
        return mesh(new float[vertices], y, new float[vertices], vertices, faces, 8);
    }

    private static ModelData mesh(float[] x, float[] y, float[] z, int leaves, int faces, int texture)
    {
        ModelData data = mock(ModelData.class);
        int[] corners = new int[faces];
        short[] textures = new short[faces];
        Arrays.fill(corners, x.length - 1);
        Arrays.fill(textures, (short) (leaves == x.length ? texture : -1));
        for (int i = 0; i < leaves; i++)
        {
            corners[i] = i;
            textures[i] = (short) texture;
        }
        when(data.getVerticesCount()).thenReturn(x.length);
        when(data.getFaceCount()).thenReturn(faces);
        when(data.getVerticesX()).thenReturn(x);
        when(data.getVerticesY()).thenReturn(y);
        when(data.getVerticesZ()).thenReturn(z);
        when(data.getFaceIndices1()).thenReturn(corners);
        when(data.getFaceIndices2()).thenReturn(corners);
        when(data.getFaceIndices3()).thenReturn(corners);
        when(data.getFaceTextures()).thenReturn(textures);
        when(data.getFaceColors()).thenReturn(new short[faces]);
        return data;
    }

    private static ModelData source(Client client, int id, ModelData copy)
    {
        ModelData source = mock(ModelData.class);
        int vertices = copy.getVerticesCount(), faces = copy.getFaceCount();
        when(source.getVerticesCount()).thenReturn(vertices);
        when(source.getFaceCount()).thenReturn(faces);
        when(source.getFaceTextures()).thenReturn(new short[faces]);
        when(source.shallowCopy()).thenReturn(copy);
        when(copy.cloneVertices()).thenReturn(copy);
        when(copy.cloneTextures()).thenReturn(copy);
        when(client.loadModelData(id)).thenReturn(source);
        return source;
    }

    @Test
    public void everyLeafIsPlacedInItsOwnBough()
    {
        for (Bough bough : new Bough[]{CROWN, SIDE})
        {
            float middle = bough == CROWN ? -35 : 135, radius = bough == CROWN ? 200 : 170;
            float top = bough == CROWN ? 690 : 580;
            ModelData data = bough == CROWN ? leaves(84, 84) : leaves(37, 48);
            assertTrue(bough.shape(data, data.getVerticesCount()));
            for (int i = 0; i < data.getVerticesCount(); i++)
            {
                float y = data.getVerticesY()[i];
                assertTrue("Leaf " + i + " never moved", y != -300);
                assertTrue("Leaf " + i + " too low", y < -top + 300);
                assertTrue("Leaf " + i + " above the tree", y >= -top - 1);
                assertEquals(middle, data.getVerticesX()[i], 1.2f * radius);
            }
        }
    }

    @Test
    public void theTrunkStaysOnTheGroundAndItsLimbsEndInsideTheLeaves()
    {
        ModelData data = trunk();
        assertTrue(Maple.trunk(data, 265));
        float[] y = data.getVerticesY();
        assertEquals(0, y[LEAVES], .001f);
        assertEquals(-480, y[264], .01f);
        for (int i = 0; i < LEAVES; i++)
        {
            assertTrue("Old leaf " + i + " outside the boughs", y[i] < -350 && y[i] > -640);
        }
        for (int i = LEAVES + 1; i < 265; i++)
        {
            assertTrue(y[i] < y[i - 1]);
        }
    }

    @Test
    public void aChangedModelStaysNative()
    {
        ModelData data = trunk();
        float[] before = data.getVerticesY().clone();
        data.getFaceTextures()[5] = -1;
        assertFalse(Maple.trunk(data, 265));
        assertArrayEquals(before, data.getVerticesY(), 0);
        ModelData bough = leaves(37, 48);
        bough.getFaceTextures()[0] = 30;
        assertFalse(SIDE.shape(bough, 37));
    }

    @Test
    public void wildAndFarmedMaplesShareTheirPartsAndOnlyGpuAddsInnerLeaves()
    {
        for (TreeVisuals.Mode mode : TreeVisuals.Mode.values())
        {
            for (boolean farmed : new boolean[]{false, true})
            {
                Client client = mock(Client.class);
                ModelData merged = mock(ModelData.class, RETURNS_SELF);
                ModelData crown = leaves(84, 84);
                ModelData wood = trunk();
                source(client, 12928, wood);
                source(client, 33240, crown);
                boolean gpu = mode == TreeVisuals.Mode.GPU;
                CanopyShadeTest inner = new CanopyShadeTest();
                inner.setUp();
                ModelData shade = inner.source.shallowCopy();
                List<ModelData> copies = new ArrayList<>();
                when(client.loadModelData(8040)).thenReturn(inner.source);
                when(inner.source.shallowCopy()).thenAnswer(call ->
                {
                    // The inner leaves are made right after the crown.
                    ModelData copy = gpu && copies.isEmpty() ? shade : leaves(37, 48);
                    copies.add(copy);
                    when(copy.cloneVertices()).thenReturn(copy);
                    when(copy.cloneTextures()).thenReturn(copy);
                    return copy;
                });
                source(client, 7768, mesh(new float[4], new float[4], new float[4], 0, 2, -1));
                int faces = 448 + 84 + 4 * 48 + (gpu ? 48 : 0) + (farmed ? 2 : 0);
                when(merged.getFaceCount()).thenReturn(faces);
                when(merged.light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(mock(Model.class));
                when(client.mergeModels(any(ModelData[].class), anyInt())).thenReturn(merged);
                if (farmed)
                {
                    assertNotNull(mode.name(), FarmModel.forForm(ObjectID.FARMING_TREE_PATCH_1,
                        ObjectID.MAPLE_TREE_FULLYGROWN_1).build(client, 0, mode));
                    verify(wood, never()).scale(anyInt(), anyInt(), anyInt());
                }
                else
                {
                    assertSame(mode.name(), merged, Crown.MAPLE.assemble(client, Autumn.NONE, mode));
                }
                verify(client).mergeModels(any(ModelData[].class),
                    eq(6 + (gpu ? 1 : 0) + (farmed ? 1 : 0)));
                verify(client, times(gpu ? 5 : 4)).loadModelData(8040);
                verify(crown, never()).recolor(anyShort(), anyShort());
            }
        }
    }
}
