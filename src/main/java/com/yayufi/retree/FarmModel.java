package com.yayufi.retree;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;

import static net.runelite.api.gameval.ObjectID.*;

// The object on the tile is a patch. Only the listed healthy, mature
// transformations of that particular patch may be replaced.
final class FarmModel
{
    private enum Patch
    {
        TREE, HARDWOOD, FRUIT, CALQUAT, WHITE;

        final Map<Integer, FarmModel> forms = new HashMap<>();

        void mature(int first, int second, FarmModel model)
        {
            forms.put(first, model);
            forms.put(second, model);
        }

        void fruit(int empty, int checkHealth, int width, int height, int ambient,
                   TreeModel trunk, TreeModel... harvest)
        {
            // Empty and fruit 1..6 are consecutive. Check-health is separate
            // (before empty for bananas) and looks like the full tree.
            for (int n = 0; n <= 6; n++)
            {
                TreeModel fruit = n == 0 ? null : harvest[n - 1];
                // Preserve native face order, including where the game inserts
                // the soil. This matters where semitransparent faces meet.
                TreeModel[] parts;
                if (this == CALQUAT)
                {
                    parts = new TreeModel[]{trunk, fruit, CALQUAT_LEAVES, LARGE_PLOT};
                }
                else if (fruit == null || empty == PALM_TREE_FULLYGROWN || empty == PAPAYA_TREE_FULLYGROWN)
                {
                    parts = new TreeModel[]{trunk, SMALL_PLOT, fruit};
                }
                else
                {
                    parts = new TreeModel[]{fruit, SMALL_PLOT, trunk};
                }
                forms.put(empty + n, new FarmModel(width, height, ambient, 0, 0, parts));
            }
            forms.put(checkHealth, forms.get(empty + 6));
        }
    }

    private static final Map<Integer, Patch> PARENTS = new HashMap<>();
    private static final Map<Integer, Integer> TOPS = new HashMap<>();
    private static final TreeModel SMALL_PLOT = part(7767, 4, 2);
    private static final TreeModel LARGE_PLOT = part(7768, 4, 2);
    private static final TreeModel CALQUAT_LEAVES = part(7961, 156, 192);
    private static final FarmModel NARROW_OAK = oak(true);

    static
    {
        pair(Patch.TREE, FARMING_TREE_PATCH_1, FARMING_TREE_PATCH_1_CANOPY);
        pair(Patch.TREE, FARMING_TREE_PATCH_2, FARMING_TREE_PATCH_2_CANOPY);
        pair(Patch.TREE, FARMING_TREE_PATCH_3, FARMING_TREE_PATCH_3_CANOPY);
        pair(Patch.TREE, FARMING_TREE_PATCH_4, FARMING_TREE_PATCH_4_CANOPY);
        pair(Patch.TREE, FARMING_TREE_PATCH_5, FARMING_TREE_PATCH_5_CANOPY);
        pair(Patch.TREE, FARMING_TREE_PATCH_6, FARMING_TREE_PATCH_6_CANOPY);
        pair(Patch.TREE, FARMING_TREE_PATCH_7, FARMING_TREE_PATCH_7_CANOPY);
        pair(Patch.HARDWOOD, FARMING_HARDWOOD_TREE_PATCH_1, FARMING_HARDWOOD_TREE_PATCH_1_CANOPY);
        pair(Patch.HARDWOOD, FARMING_HARDWOOD_TREE_PATCH_2, FARMING_HARDWOOD_TREE_PATCH_2_CANOPY);
        pair(Patch.HARDWOOD, FARMING_HARDWOOD_TREE_PATCH_3, FARMING_HARDWOOD_TREE_PATCH_3_CANOPY);
        pair(Patch.HARDWOOD, FARMING_HARDWOOD_TREE_PATCH_4, FARMING_HARDWOOD_TREE_PATCH_4_CANOPY);
        pair(Patch.HARDWOOD, FARMING_HARDWOOD_TREE_PATCH_5, FARMING_HARDWOOD_TREE_PATCH_5_CANOPY);
        for (int id : new int[]{FARMING_FRUIT_TREE_PATCH_1, FARMING_FRUIT_TREE_PATCH_2,
            FARMING_FRUIT_TREE_PATCH_3, FARMING_FRUIT_TREE_PATCH_4, FARMING_FRUIT_TREE_PATCH_5,
            FARMING_FRUIT_TREE_PATCH_6, FARMING_FRUIT_TREE_PATCH_7})
        {
            PARENTS.put(id, Patch.FRUIT);
        }
        PARENTS.put(FARMING_CALQUAT_TREE_PATCH, Patch.CALQUAT);
        PARENTS.put(FARMING_CALQUAT_TREE_PATCH_2, Patch.CALQUAT);
        PARENTS.put(FARMING_CALQUAT_TREE_PATCH_3, Patch.CALQUAT);

        PARENTS.put(GARDEN_WHITE_TREE_PATCH, Patch.WHITE);

        // Width and height use the game's scale units, with 128 = native.
        // Leave room for the neighboring patches and keep roots on the soil.
        // Use one enlargement factor per textured tree, including its separate top.
        Patch.TREE.mature(OAK_TREE_FULLYGROWN_1, OAK_TREE_FULLYGROWN_2, oak(false));
        Patch.TREE.mature(WILLOW_TREE_FULLYGROWN_1, WILLOW_TREE_FULLYGROWN_2,
            tree(160, 160, part(8137, 206, 291)));
        Patch.TREE.mature(MAPLE_TREE_FULLYGROWN_1, MAPLE_TREE_FULLYGROWN_2,
            planted(128, 25, 0, LARGE_PLOT, Maple.parts()));
        Patch.TREE.mature(YEW_TREE_FULLYGROWN_1, YEW_TREE_FULLYGROWN_2,
            tree(161, 161, part(8143, 198, 320)));
        Patch.TREE.mature(MAGIC_TREE_FULLYGROWN_1, MAGIC_TREE_FULLYGROWN_2,
            tree(154, 154, part(7987, 314, 537)));
        Patch.HARDWOOD.mature(TEAK_TREE_FULLYGROWN_CLAIMXP, TEAK_TREE_FULLYGROWN,
            tree(158, 156, part(33229, 341, 337)));
        Patch.HARDWOOD.mature(MAHOGANY_TREE_FULLYGROWN_CLAIMXP, MAHOGANY_TREE_FULLYGROWN,
            new FarmModel(146, 146, 25, 0, MAHOGANY_TREE_FULLYGROWN_TOP,
                part(33235, 122, 194), LARGE_PLOT, part(33240, 84, 84)));
        Patch.HARDWOOD.mature(CAMPHOR_TREE_FULLYGROWN_CLAIMXP, CAMPHOR_TREE_FULLYGROWN,
            tropical(144, part(58626, 243, 425).textures(8, 194, 60, 195)));
        Patch.HARDWOOD.mature(IRONWOOD_TREE_FULLYGROWN_CLAIMXP, IRONWOOD_TREE_FULLYGROWN,
            planted(112, 15, 500, SMALL_PLOT, Ironwood.parts()));
        Patch.HARDWOOD.mature(ROSEWOOD_TREE_FULLYGROWN_CLAIMXP, ROSEWOOD_TREE_FULLYGROWN,
            planted(112, 15, 500, SMALL_PLOT, Rosewood.parts()));

        // Each harvest mesh contains the entire visible crop for that count.
        // Reuse it intact, never infer a number of fruit from its geometry.
        Patch.FRUIT.fruit(APPLE_TREE_FULLYGROWN, APPLE_TREE_CLAIM_XP,
            168, 179, 25, part(7921, 181, 307),
            part(7923, 42, 62), part(7924, 84, 124), part(7925, 126, 186),
            part(7926, 168, 248), part(7927, 210, 310), part(7928, 252, 372));
        Patch.FRUIT.fruit(BANANA_TREE_FULLYGROWN, BANANA_TREE_CLAIM_XP,
            163, 171, 25, part(7935, 285, 339),
            part(7936, 10, 16), part(7937, 20, 32), part(7938, 30, 48),
            part(7939, 40, 64), part(7940, 50, 80), part(7941, 60, 96));
        Patch.FRUIT.fruit(ORANGE_TREE_FULLYGROWN, ORANGE_TREE_CLAIM_XP,
            165, 177, 25, part(8051, 171, 318),
            part(8056, 32, 46), part(8057, 66, 92), part(8058, 100, 138),
            part(8059, 132, 184), part(8060, 166, 230), part(8061, 200, 276));
        Patch.FRUIT.fruit(CURRY_TREE_FULLYGROWN, CURRY_TREE_CLAIM_XP,
            163, 173, 25, part(7969, 89, 159).colors(10023, 7975),
            part(7970, 83, 56), part(7971, 166, 112), part(7972, 250, 169),
            part(7973, 334, 226), part(7974, 418, 283), part(7975, 500, 340));
        Patch.FRUIT.fruit(PAPAYA_TREE_FULLYGROWN, PAPAYA_TREE_CLAIM_XP,
            163, 175, 30, part(8083, 426, 501),
            part(8084, 24, 33), part(8085, 49, 73), part(8086, 74, 111),
            part(8087, 96, 145), part(8088, 120, 183), part(8089, 148, 226));
        Patch.FRUIT.fruit(PALM_TREE_FULLYGROWN, PALM_TREE_CLAIM_XP,
            128, 128, 25, Palm.coconut(8069, 445, 454).colors(21696, 18859, 21815, 19222),
            Palm.coconut(8070, 12, 20), Palm.coconut(8071, 24, 40), Palm.coconut(8072, 36, 60),
            Palm.coconut(8073, 48, 80), Palm.coconut(8074, 60, 100), Palm.coconut(8075, 72, 120));
        Patch.FRUIT.fruit(PINEAPPLE_TREE_FULLYGROWN, PINEAPPLE_TREE_CLAIM_XP,
            138, 138, 25, part(8097, 474, 424),
            part(8098, 79, 126), part(8099, 158, 252), part(8100, 237, 378),
            part(8101, 316, 504), part(8102, 395, 630), part(8103, 474, 756));
        Patch.FRUIT.fruit(DRAGONFRUIT_TREE_FULLYGROWN, DRAGONFRUIT_TREE_CLAIM_XP,
            148, 151, 10, part(36648, 682, 1189),
            part(36661, 148, 363), part(36655, 296, 726), part(36657, 444, 1089),
            part(36667, 592, 1452), part(36675, 740, 1815), part(36671, 888, 2190));
        Patch.CALQUAT.fruit(CALQUAT_TREE_FULLYGROWN, CALQUAT_TREE_CLAIMXP,
            156, 165, 25, part(7960, 155, 280),
            part(7943, 19, 34), part(7944, 38, 68), part(7945, 57, 102),
            part(7946, 76, 136), part(7947, 95, 170), part(7948, 114, 204));

        // The white tree in Varrock's garden, bare or with one to four fruit.
        TreeModel wood = white(9221, 590, 1088), leaves = white(9216, 315, 252);
        TreeModel[] fruit = {null, white(9211, 43, 62), white(9212, 86, 124),
            white(9213, 129, 186), white(9214, 172, 248)};
        for (int n = 0; n < fruit.length; n++)
        {
            Patch.WHITE.forms.put(GARDEN_WHITE_TREE_FULLYGROWN + n,
                new FarmModel(154, 154, 25, 0, 0, wood, leaves, fruit[n]));
        }
    }

    private static TreeModel white(int id, int vertices, int faces)
    {
        return part(id, vertices, faces).colors(21712, 2167, 21714, 2159, 21720, 2157, 5338, 5198);
    }

    private static void pair(Patch family, int base, int top)
    {
        PARENTS.put(base, family);
        TOPS.put(base, top);
    }

    static boolean isPatch(int id)
    {
        return PARENTS.containsKey(id);
    }

    static FarmModel forForm(int parent, int child)
    {
        Patch family = PARENTS.get(parent);
        FarmModel model = family == null ? null : family.forms.get(child);
        if (model != null && model.topForm == OAK_TREE_FULLYGROWN_TOP
            && (parent == FARMING_TREE_PATCH_6 || parent == FARMING_TREE_PATCH_7))
        {
            return NARROW_OAK;
        }
        return model;
    }

    static int topParent(int parent)
    {
        return TOPS.getOrDefault(parent, -1);
    }

    private static TreeModel part(int id, int vertices, int faces)
    {
        return TreeModel.tree(id, vertices, faces, (data, count) ->
        {
            if (id == 7767 || id == 7768)
            {
                // Both plot meshes must remain flat.
                for (int i = 0; i < count; i++)
                {
                    if (data.getVerticesY()[i] != 0)
                    {
                        return false;
                    }
                }
                return true;
            }
            if (Growth.height(data.getVerticesX(), data.getVerticesY(), data.getVerticesZ(), count) <= 0)
            {
                return false;
            }
            if (id == 8143)
            {
                Canopy.yew(data, 0, 12);
            }
            return true;
        });
    }

    private static FarmModel oak(boolean narrow)
    {
        TreeModel leaves = part(8043, 84, 84);
        if (narrow)
        {
            leaves.scale(96, 112, 96);
        }
        return new FarmModel(154, 154, 25, 0,
            narrow ? OAK_TREE_FULLYGROWN_NARROWTOP : OAK_TREE_FULLYGROWN_TOP,
            part(8041, 116, 203), LARGE_PLOT, leaves);
    }

    // The same tree as in the wild, standing in the plot.
    private static FarmModel planted(int scale, int ambient, int contrast, TreeModel plot, TreeModel... wild)
    {
        TreeModel[] parts = Arrays.copyOf(wild, wild.length + 1);
        parts[wild.length] = plot;
        return new FarmModel(scale, scale, ambient, contrast, 0, parts);
    }

    private static FarmModel tree(int width, int height, TreeModel trunk)
    {
        return new FarmModel(width, height, 25, 0, 0, trunk, LARGE_PLOT);
    }

    private static FarmModel tropical(int scale, TreeModel trunk)
    {
        return new FarmModel(scale, scale, 15, 500, 0, trunk, SMALL_PLOT);
    }

    final int topForm;
    private final int width;
    private final int height;
    private final int ambient;
    private final int contrast;
    private final TreeModel[] parts;

    private FarmModel(int width, int height, int ambient, int contrast, int topForm, TreeModel... parts)
    {
        this.width = width;
        this.height = height;
        this.ambient = ambient;
        this.contrast = contrast;
        this.topForm = topForm;
        this.parts = parts;
    }

    boolean needsLeafSorting()
    {
        return topForm != 0 || parts[0].needsLeafSorting();
    }

    Model build(Client client, int turn, TreeVisuals.Mode mode)
    {
        ModelData[] copies = new ModelData[parts.length + 1];
        ModelData inner = null;
        int count = 0;
        for (TreeModel part : parts)
        {
            if (part == null)
            {
                continue;
            }
            ModelData data = part.detached(client, Autumn.NONE);
            if (data == null)
            {
                return null;
            }
            // One transform around the planting point for branches and fruit.
            // The soil stays exactly the same size through the entire harvest.
            if (part != SMALL_PLOT && part != LARGE_PLOT)
            {
                if (width != 128 || height != 128)
                {
                    data.scale(width, height, width);
                }
                if (mode == TreeVisuals.Mode.GPU && inner == null)
                {
                    inner = part.shade(client, data);
                }
            }
            copies[count++] = data;
        }
        // Keep native parts in order and light the entire patch once.
        copies[count] = inner;
        ModelData merged = inner == null ? client.mergeModels(copies, count)
            : TreeModel.mergeWithShade(client, copies, count);
        return merged == null ? null : TreeModel.light(merged, turn, ambient, contrast);
    }
}
