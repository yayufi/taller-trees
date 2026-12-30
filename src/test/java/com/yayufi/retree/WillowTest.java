package com.yayufi.retree;

import java.util.Arrays;
import net.runelite.api.Client;
import net.runelite.api.ModelData;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class WillowTest
{
    private static final int[][] BOUGHS = {{65, 19}, {84, 13}, {97, 13}, {110, 13}};

    private final float[] x = new float[127];
    private final float[] y = new float[127];
    private final float[] z = new float[127];
    private short[] textures;
    private ModelData tree;

    // A plain version of the game's forked willow: a pole and four bells.
    @Before
    public void forkedWillow()
    {
        for (int i = 0; i < 65; i++)
        {
            x[i] = -60 + i;
            y[i] = -4 * i;
            z[i] = -30;
        }
        for (int[] bough : BOUGHS)
        {
            bell(bough[0], bough[1]);
        }
        tree = mesh(x, y, z, 65, 58, 208);
        textures = tree.getFaceTextures();
    }

    private void bell(int first, int count)
    {
        ring(first, 6, 48, 262);
        ring(first + 6, 6, 48, 94);
        if (count == 19)
        {
            ring(first + 12, 6, 24, 292);
        }
        y[first + count - 1] = count == 19 ? -308 : -282;
        x[first + count - 1] = z[first + count - 1] = 0;
    }

    private void ring(int first, int count, float radius, float height)
    {
        for (int i = 0; i < count; i++)
        {
            double angle = 2 * Math.PI * i / count;
            x[first + i] = radius * (float) Math.cos(angle);
            z[first + i] = radius * (float) Math.sin(angle);
            y[first + i] = -height;
        }
    }

    // One face per leaf vertex is enough to mark its material.
    private static ModelData mesh(float[] x, float[] y, float[] z, int firstLeaf, int leaves, int faces)
    {
        ModelData data = mock(ModelData.class);
        int[] corners = new int[faces];
        short[] textures = new short[faces];
        Arrays.fill(textures, (short) -1);
        for (int i = 0; i < leaves; i++)
        {
            corners[i] = firstLeaf + i;
            textures[i] = 30;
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

    @Test
    public void everyCurtainKeepsOneLengthSoItsTextureNeverRepeats()
    {
        assertTrue(Willow.LEANING.shape(tree, x.length));
        float[] lengths = {330, 300, 350, 290};
        for (int b = 0; b < BOUGHS.length; b++)
        {
            int first = BOUGHS[b][0];
            for (int i = first; i < first + 6; i++)
            {
                assertEquals(lengths[b], y[i + 6] - y[i], .01f);
            }
        }
    }

    @Test
    public void boughsFallAwayFromTheTrunkAndHangAboveTheGround()
    {
        assertTrue(Willow.LEANING.shape(tree, x.length));
        for (int[] bough : BOUGHS)
        {
            int peak = bough[0] + bough[1] - 1;
            int inner = bough[0], outer = bough[0];
            for (int i = bough[0]; i < bough[0] + 6; i++)
            {
                inner = Math.hypot(x[i], z[i]) < Math.hypot(x[inner], z[inner]) ? i : inner;
                outer = Math.hypot(x[i], z[i]) > Math.hypot(x[outer], z[outer]) ? i : outer;
                assertTrue("Bough above its own tip", y[i] > y[peak]);
                assertTrue("Leaves too close to the ground", y[i + 6] < -150);
            }
            assertTrue(y[outer] > y[inner]);
        }
    }

    @Test
    public void aChangedTreeStaysNative()
    {
        float[] original = y.clone();
        textures[70 - 65] = 8;
        assertFalse(Willow.LEANING.shape(tree, x.length));
        assertArrayEquals(original, y, 0);
    }

    @Test
    public void theTreeBringsItsCrownAndTheInnerLeavesOnlyInGpuMode()
    {
        for (TreeVisuals.Mode mode : TreeVisuals.Mode.values())
        {
            Client client = mock(Client.class);
            ModelData merged = mock(ModelData.class);
            forkedWillow();
            source(client, 5528, tree);
            source(client, 8137, crown());
            CanopyShadeTest inner = new CanopyShadeTest();
            inner.setUp();
            when(client.loadModelData(8040)).thenReturn(inner.source);
            boolean gpu = mode == TreeVisuals.Mode.GPU;
            when(merged.getFaceCount()).thenReturn(208 + 291 + (gpu ? 48 : 0));
            when(client.mergeModels(any(ModelData[].class), anyInt())).thenReturn(merged);
            assertSame(merged, Crown.WILLOW_TREE2.assemble(client, Autumn.NONE, mode));
            verify(client, gpu ? times(1) : never()).loadModelData(8040);
            verify(client).mergeModels(any(ModelData[].class), eq(gpu ? 3 : 2));
        }
    }

    @Test
    public void theCrownCoversTheTopOfEveryBough()
    {
        ModelData crown = crown();
        assertTrue(Willow.LEANING_CROWN.shape(crown, 206));
        assertTrue(Willow.LEANING.shape(tree, x.length));
        float peak = 0;
        for (float height : crown.getVerticesY())
        {
            assertTrue(Float.isFinite(height));
            peak = Math.min(peak, height);
        }
        assertEquals(crown.getVerticesY()[188], peak, 0);
        for (int i = 65; i < 123; i++)
        {
            assertTrue("Bough above the crown", y[i] > peak + 40);
        }
        // The second limb starts inside the trunk and ends inside the crown.
        assertEquals(-215, crown.getVerticesY()[0], .01f);
        assertTrue(crown.getVerticesY()[102] > peak + 200);
    }

    // The farmed willow's wood, then its rings of leaves.
    private static ModelData crown()
    {
        float[] x = new float[206], y = new float[206], z = new float[206];
        for (int i = 0; i < 206; i++)
        {
            double angle = 2.4 * i;
            float radius = 150, height;
            if (i < 103)
            {
                radius = 20;
                height = 382 * i / 102f;
            }
            else if (i == 188)
            {
                radius = 0;
                height = 517;
            }
            else if (i > 188 && i < 199)
            {
                height = 480;
            }
            else if (i < 132 || i > 198)
            {
                height = i % 3 == 0 ? 484 : i % 3 == 1 ? 461 : 414;
            }
            else
            {
                boolean hem = i % 2 == 0;
                height = i < 152 ? hem ? 331 : 426 : i < 172 ? hem ? 162 : 378 : hem ? 66 : 258;
            }
            x[i] = radius * (float) Math.cos(angle);
            z[i] = radius * (float) Math.sin(angle);
            y[i] = -height;
        }
        return mesh(x, y, z, 103, 103, 291);
    }

    private static void source(Client client, int id, ModelData copy)
    {
        ModelData source = mock(ModelData.class);
        int vertices = copy.getVerticesCount(), faces = copy.getFaceCount();
        when(source.getVerticesCount()).thenReturn(vertices);
        when(source.getFaceCount()).thenReturn(faces);
        when(source.getFaceColors()).thenReturn(new short[faces]);
        when(source.shallowCopy()).thenReturn(copy);
        when(copy.cloneVertices()).thenReturn(copy);
        when(copy.cloneColors()).thenReturn(copy);
        when(client.loadModelData(id)).thenReturn(source);
    }
}
