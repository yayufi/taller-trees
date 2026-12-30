package com.yayufi.retree;

import java.util.EnumSet;
import net.runelite.api.ModelData;
import net.runelite.api.gameval.ObjectID;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class TreeCoverageTest
{
    @Test
    public void allCatalogEntriesAreReachable()
    {
        EnumSet<Crown> seen = EnumSet.noneOf(Crown.class);
        int count = 0;
        for (int id = 0; id <= 65535; id++)
        {
            Crown crown = Crown.forObject(id);
            if (crown != null)
            {
                count++;
                seen.add(crown);
            }
        }
        assertEquals(166, count);
        assertEquals(EnumSet.allOf(Crown.class), seen);
    }

    @Test
    public void coversRegionalSceneryAndWoodcuttingTrees()
    {
        int[] ids = {
            ObjectID.WILLOWTREE, ObjectID.WILLOW_TREE2, ObjectID.WILLOW_TREE3, ObjectID.WILLOW_TREE4,
            ObjectID.MAPLETREE, ObjectID.YEWTREE, ObjectID.MAGICTREE, ObjectID.HOLLOW_TREE,
            ObjectID.TEAKTREE, ObjectID.ACHEY_TREE, ObjectID.MAHOGANYTREE, ObjectID.CAMPHOR_TREE, ObjectID.JATOBA_TREE,
            ObjectID.IRONWOOD_TREE, ObjectID.ROSEWOOD_TREE, ObjectID.EVERGREEN, ObjectID.EVERGREEN_SNOWY,
            ObjectID.PRIF_TREE_NORMAL_1, ObjectID.AVIUM_TREE_1, ObjectID.JUNGLETREE2_KARAMJA,
            ObjectID.TLATI_TREE_SMALL01_DEFAULT01, ObjectID.TREE_MANGROVE02_DEFAULT02,
            ObjectID.TREE_AUTUMN01, ObjectID.TREE2_AUTUMN02, ObjectID.KEBOS_FARMING_GUILD_TREE_FANCY,
            ObjectID.DARKWOOD_TREE_DEFAULT02, ObjectID.AVIUM_ACACIA_1,
            ObjectID.TREE_PINE_BRACKENTOP01, ObjectID.TREE_PINE_BRACKENTOP02, ObjectID.TREE_PINE_BRACKENTOP03,
            ObjectID.TREE_REDWOOD_DEFAULT01, ObjectID.TREE_REDWOOD_DEFAULT02, ObjectID.TREE_REDWOOD_DEFAULT03,
            ObjectID.XMAS24_TREE01_SNOW01, ObjectID.XMAS24_TREE02_SNOW01, ObjectID.XMAS24_OAKTREE01_SNOW01
        };
        for (int id : ids)
        {
            assertNotNull("Missing tree " + id, Crown.forObject(id));
        }
    }

    @Test
    public void wholePalmVariantsUseTheirNativeModelsAndTerrain()
    {
        for (int id : new int[]{
            ObjectID.PALM_UPDATE01, ObjectID.PALM_UPDATE02, ObjectID.PALM_UPDATE03,
            ObjectID.CRAB_PALM_UPDATE01, ObjectID.CRAB_PALM_UPDATE02, ObjectID.CRAB_PALM_UPDATE03,
            ObjectID.TT_PALM_1, ObjectID.TT_PALM_2, ObjectID.TT_PALM_3, ObjectID.PALM, ObjectID.PALM2,
            ObjectID.ARDRIGAL_PALM_FULL, ObjectID.ARDRIGAL_PALM_EMPTY, ObjectID.TREE_PALM01_ALIVE01,
            ObjectID.KHARAZI_JUNGLE_PALM, ObjectID.MM_BUSH_JUNGLE_PALM, ObjectID.ZQQUEST_HIDYTREE,
            ObjectID.MEDPLANT, ObjectID.MEDPLANT_KARAMJA, ObjectID.MEDPLANT_SWAMP,
            ObjectID.PLANT_TROPICAL_FAN02_SMALL, ObjectID.PLANT_TROPICAL_FAN02_MEDIUM,
            ObjectID.PLANT_TROPICAL_FAN01_SMALL, ObjectID.PLANT_TROPICAL_FAN01_MEDIUM,
            ObjectID.PLANT_TROPICAL_FAN01_LARGE,
            ObjectID.DEAL_PALM_1, ObjectID.DEAL_PALM_2, ObjectID.DEAL_PALM_3})
        {
            Crown palm = Crown.forObject(id);
            assertNotNull("Missing palm " + id, palm);
            assertTrue(palm.isPalm() && palm.completeTree() && palm.terrain() != null);
        }
    }

    @Test
    public void leavesDeadHugeSegmentedAndSpecialObjectsAlone()
    {
        int[] ids = {
            ObjectID.REDWOODTREE_L, ObjectID.REDWOODTREE_R, ObjectID.REDWOODTREE_BOTTOM_CORN1,
            ObjectID.REDWOODTREE_L_CUT, ObjectID.REDWOODTREE_R_CUT, ObjectID.REDWOOD_TREE_FULLYGROWN_0_5,
            ObjectID.REDWOODTREE_CANOPY_UPPER_SIDE1, ObjectID.TREE_REDWOOD_ICON01, ObjectID.TREE_REDWOOD_ICON04,
            ObjectID.AVIUM_ACACIA_CANOPY_1, ObjectID.AVIUM_STONEPINE_BASE_1, ObjectID.AVIUM_STONEPINE_CANOPY_1,
            ObjectID.AVIUM_OAK_1, ObjectID.REGICIDE_TREE_LARGE2,
            ObjectID.TREE_PALM03_BASE, ObjectID.TREE_PALM03_MID, ObjectID.TREE_PALM03_TOP,
            ObjectID.TREE_PALM01_DEAD01, ObjectID.ALDARIN_POTTED01_PALM01, ObjectID.PALM_TREE_STUMP,
            ObjectID.AVIUM_OAK_1_STUMP, ObjectID.TREE_PINE_BRACKENTOP01_STUMP01, ObjectID.TREE_PINE_DARKFROST01,
            ObjectID.DEADTREE1, ObjectID.REGICIDE_TREE_DEAD1, ObjectID.WILD6_TREE_A, ObjectID.TREE_PINE_DEAD01,
            ObjectID.TREESTUMP, ObjectID.OAKTREE_STUMP, ObjectID.MAPLE_TREE_STUMP,
            ObjectID.WILLOW_TREE2OR3OR4_STUMP, ObjectID.MAPLE_TREE_FULLYGROWN_2, ObjectID.ARCTIC_PINE,
            ObjectID.BAMBOO_TREE_BASE, ObjectID.TLATI_TREE_MIDDLE01, ObjectID.TREE_UPDATE_2,
            ObjectID.PRIF_TREE_NORMAL_2, ObjectID.DARKWOOD_TREE_DEFAULT01, ObjectID.TREE_CYPRESS01_TALL01,
            ObjectID.BLISTERWOOD_TREE, ObjectID.BANANATREEFULL, -1, Integer.MAX_VALUE
        };
        for (int id : ids)
        {
            assertNull("Unexpected tree " + id, Crown.forObject(id));
        }
    }

    @Test
    public void eachProfileAnchorsItsRootsAndPreservesBranchOrder()
    {
        for (Growth growth : Growth.values())
        {
            float[] x = new float[101];
            float[] y = new float[101];
            float[] z = new float[101];
            for (int i = 0; i <= 100; i++)
            {
                x[i] = 100;
                y[i] = -i;
                z[i] = -100;
            }
            assertTrue(growth.shape(x, y, z, y.length));
            assertEquals(0f, y[0], .001f);
            assertTrue(x[0] > 100 && x[0] < 150);
            assertEquals(-100 * (1 + growth.extraHeight), y[100], .001f);
            assertTrue(growth.extraHeight >= .15f && growth.extraHeight <= .85f);
            for (int i = 1; i <= 100; i++)
            {
                assertTrue(y[i] < y[i - 1]);
                assertTrue(x[i] > 100 && x[i] <= 190);
                assertEquals(-x[i], z[i], .001f);
            }
        }
    }

    @Test
    public void willowHangingBranchesStayVertical()
    {
        float[] x = {100, 100, 100};
        float[] y = {-16, -75, -100};
        assertTrue(Growth.DRAPED.shape(x, y, new float[3], 3));
        assertEquals(x[0], x[1], .001f);
        assertEquals(x[0], x[2], .001f);
    }

    @Test
    public void classicTreesHaveBroadRootsThickTrunksAndFullCrowns()
    {
        float[] x = {100, 100, 100, 100};
        float[] y = {0, -11, -42, -100};
        assertTrue(Growth.CLASSIC.shape(x, y, new float[4], 4));
        assertArrayEquals(new float[]{140, 188, 147, 147}, x, .001f);
        assertEquals(-168, y[3], .001f);
    }

    @Test
    public void snowRisesWithTheLeavesUnderneath()
    {
        // The snow's own height is a little above the tree's.
        float[] x = {60, 90, 0}, y = {-250, -200, -292}, z = {0, 40, 0};
        float[] leafX = {60, 90, 0, 0}, leafY = {-250, -200, -290, 0}, leafZ = {0, 40, 0, 0};
        ModelData snow = mock(ModelData.class);
        when(snow.getVerticesX()).thenReturn(x);
        when(snow.getVerticesY()).thenReturn(y);
        when(snow.getVerticesZ()).thenReturn(z);
        assertTrue(Growth.CLASSIC.snow(290).shape(snow, 3));
        assertTrue(Growth.CLASSIC.shape(leafX, leafY, leafZ, 4));
        for (int i = 0; i < 3; i++)
        {
            assertTrue("Leaf through the snow", y[i] < leafY[i] - 5 && y[i] > leafY[i] - 20);
            assertEquals(leafX[i] * 1.04f, x[i], .01f);
            assertEquals(leafZ[i] * 1.04f, z[i], .01f);
        }
    }

    @Test
    public void maplesLiftTheCrownWithoutChangingLeafAspect()
    {
        float[] x = {100, 100, 100, 100};
        float[] y = {0, -11, -42, -100};
        assertTrue(Growth.MAPLE.shape(x, y, new float[4], 4));
        assertArrayEquals(new float[]{140, 188, 150, 150}, x, .001f);
        assertEquals(-42 * 1.50 - 20, y[2], .001);
        assertEquals(-170, y[3], .001f);
    }

    @Test
    public void magicTreeScalesStarsAndLeavesAsOneCrown()
    {
        float[] x = {100, 100, 100};
        float[] y = {-44, -53, -100};
        assertTrue(Growth.MAGIC.shape(x, y, new float[3], 3));
        assertEquals(-9 * 1.40f, y[1] - y[0], .001f);
        assertEquals(-47 * 1.40f, y[2] - y[1], .001f);
        assertEquals(-132, y[2], .001f);
        assertEquals(140, x[2], .001f);
    }

    @Test
    public void wholeTropicalTreesStayBelowTheNeighboringThreeLevelTrees()
    {
        for (int height : new int[]{403, 423, 477})
        {
            float[] x = {100, 100, 100};
            float[] y = {0, -278, -height};
            assertTrue(Growth.FLAT.shape(x, y, new float[3], 3));
            assertEquals(1.36f * height, -y[2], .001f);
            assertTrue(-y[2] < 480 + 180);
            assertArrayEquals(new float[]{109, 128, 128}, x, .001f);
            assertEquals(1.28f * (height - 278), y[1] - y[2], .001f);
        }
    }

    @Test
    public void submergedRootDepthStaysTheSame()
    {
        float[] y = {51, 0, -100};
        assertTrue(Growth.FLAT.shape(new float[3], y, new float[3], 3));
        assertEquals(51, y[0], .001f);
        assertEquals(0, y[1], .001f);
    }
}
