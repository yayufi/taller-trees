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

// Maples, ironwoods and rosewoods keep their trunk and get new boughs.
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
    public void hardwoodTrunksGrowWithoutLeavingTheGround()
    {
        // Wood vertices only, the tufts of leaves become the inside of a bough.
        for (boolean iron : new boolean[]{true, false})
        {
            int count = iron ? 509 : 413, first = iron ? 311 : 359;
            float[] x = new float[count], y = new float[count], z = new float[count];
            for (int i = 0; i < count; i++)
            {
                x[i] = z[i] = i % 7;
                y[i] = i < first ? -300 - i % 5 : -360f * (i - first) / (count - 1 - first);
            }
            ModelData data = mesh(x, y, z, 250, iron ? 479 : 331, 8);
            assertTrue(iron ? Ironwood.trunk(data, count) : Rosewood.trunk(data, count));
            assertEquals(0, y[first], 0);
            for (int i = first + 1; i < count; i++)
            {
                assertTrue(y[i] < y[i - 1]);
            }
            assertTrue("Limbs reach the leaves", y[count - 1] < -500 && y[count - 1] > -600);
        }
    }

    @Test
    public void solidLeavesNeverRunPastTheEdgeOfTheirTexture()
    {
        // Upper and lower corner of each panel's sides, all the way around.
        int[][] sides = {{12, 13}, {15, 14}, {23, 24}, {21, 22}, {19, 20}, {17, 18}};
        for (float phase = 0; phase < 6; phase += .5f)
        {
            ModelData data = leaves(37, 48);
            assertTrue(new Bough(0, 0, 155, 630, 205, phase).solid().shape(data, 37));
            float[][] at = {data.getVerticesX(), data.getVerticesY(), data.getVerticesZ()};
            for (int i = 0; i < 6; i++)
            {
                int[] side = sides[i], next = sides[(i + 1) % 6];
                int first = i == 0 ? 25 : 26 + 2 * i, second = i == 5 ? 25 : 28 + 2 * i;
                assertParallel(at, side[0], next[0], side[1], next[1]);
                assertParallel(at, first, second, i == 0 ? 26 : 25 + 2 * i, i == 5 ? 26 : 27 + 2 * i);
            }
        }
    }

    private static void assertParallel(float[][] at, int a, int b, int c, int d)
    {
        float[] upper = new float[3], lower = new float[3];
        for (int i = 0; i < 3; i++)
        {
            upper[i] = at[i][b] - at[i][a];
            lower[i] = at[i][d] - at[i][c];
        }
        assertEquals(0, upper[1], .01f);
        assertEquals(0, lower[1], .01f);
        assertEquals(0, (upper[0] * lower[2] - upper[2] * lower[0]) / (upper[0] * lower[0] + upper[2] * lower[2]), .001f);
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
    public void solidLeavesReplaceOnlyTheChosenRows()
    {
        Client client = mock(Client.class);
        ModelData copy = leaves(37, 48);
        ModelData source = source(client, 8040, copy);
        assertSame(copy, SIDE.leaves(202).cap(12, 25, 203).detached(client, Autumn.NONE));
        for (int i = 0; i < 37; i++)
        {
            assertEquals("Leaf " + i, i >= 12 && i < 25 ? 203 : 8, copy.getFaceTextures()[i]);
        }
        assertArrayEquals(new short[48], source.getFaceTextures());
    }

    @Test
    public void wildAndFarmedTreesShareTheirPartsAndOnlyGpuAddsInnerLeaves()
    {
        check(Crown.MAPLE, trunk(), 12928, 4, 7768,
            FarmModel.forForm(ObjectID.FARMING_TREE_PATCH_1, ObjectID.MAPLE_TREE_FULLYGROWN_1), 128);
        check(Crown.IRONWOOD, hardwood(509, 479), 58643, 4, 7767,
            FarmModel.forForm(ObjectID.FARMING_HARDWOOD_TREE_PATCH_1, ObjectID.IRONWOOD_TREE_FULLYGROWN), 112);
        check(Crown.ROSEWOOD, hardwood(413, 331), 58661, 3, 7767,
            FarmModel.forForm(ObjectID.FARMING_HARDWOOD_TREE_PATCH_1, ObjectID.ROSEWOOD_TREE_FULLYGROWN), 112);
    }

    private static ModelData hardwood(int vertices, int faces)
    {
        float[] y = new float[vertices];
        Arrays.fill(y, -300);
        return mesh(new float[vertices], y, new float[vertices], 0, faces, 8);
    }

    private static void check(Crown wild, ModelData wood, int id, int boughs, int plot, FarmModel farm, int scale)
    {
        for (TreeVisuals.Mode mode : TreeVisuals.Mode.values())
        {
            for (boolean farmed : new boolean[]{false, true})
            {
                Client client = mock(Client.class);
                ModelData merged = mock(ModelData.class, RETURNS_SELF);
                ModelData crown = leaves(84, 84);
                clearInvocations(wood);
                if (id == 12928)
                {
                    wood = trunk();
                }
                source(client, id, wood);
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
                source(client, plot, mesh(new float[4], new float[4], new float[4], 0, 2, -1));
                int faces = wood.getFaceCount() + 84 + boughs * 48 + (gpu ? 48 : 0) + (farmed ? 2 : 0);
                when(merged.getFaceCount()).thenReturn(faces);
                when(merged.light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(mock(Model.class));
                when(client.mergeModels(any(ModelData[].class), anyInt())).thenReturn(merged);
                if (farmed)
                {
                    assertNotNull(wild + " " + mode, farm.build(client, 0, mode));
                    verify(wood, scale == 128 ? never() : times(1)).scale(scale, scale, scale);
                }
                else
                {
                    assertSame(wild + " " + mode, merged, wild.assemble(client, Autumn.NONE, mode));
                }
                verify(client).mergeModels(any(ModelData[].class),
                    eq(2 + boughs + (gpu ? 1 : 0) + (farmed ? 1 : 0)));
                verify(client, times(boughs + (gpu ? 1 : 0))).loadModelData(8040);
                verify(crown, never()).recolor(anyShort(), anyShort());
            }
        }
    }
}
