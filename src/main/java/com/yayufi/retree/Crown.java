package com.yayufi.retree;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.gameval.ObjectID;

import static com.yayufi.retree.TreeModel.tree;

// Explicit object IDs distinguish live trees from stumps, farming stages,
// dead scenery also named "Tree", and separate sections of a larger tree.
// Each entry reuses a lit model for each orientation encountered.
enum Crown
{
    // Ordinary trees and oaks
    TREE(tree(1570, 90, 110, Growth.CLASSIC).colors(3470, 5665), ObjectID.TREE, ObjectID.NEWBIETREE),
    LIGHT(tree(1570, 90, 110, Growth.CLASSIC).colors(3470, 5029), ObjectID.LIGHTTREE),
    ROUND(tree(1637, 118, 128, Growth.CLASSIC).colors(3470, 5665), ObjectID.TREE2, ObjectID.NEWBIETREE2),
    ROUND_LIGHT(tree(1637, 118, 128, Growth.CLASSIC).colors(3470, 5029), ObjectID.LIGHTTREE2),
    SMALL(tree(1637, 118, 128, Growth.CLASSIC).scale(100, 100, 100), ObjectID.TREE3),
    OAK(tree(1571, 100, 114, Growth.CLASSIC).colors(3470, 5665), ObjectID.OAKTREE, ObjectID.NEWBIEOAKTREE,
        ObjectID.OAKTREE_NOOP),
    PLAIN_TREE(tree(1570, 90, 110, Growth.CLASSIC), ObjectID.TREE5),
    TREE_NORMAL_DEFAULT01(tree(1637, 118, 128, Growth.CLASSIC).textures(8, 90, 60, 89),
        ObjectID.TREE_NORMAL_DEFAULT01),
    TREE_OAK_DEFAULT01(tree(1571, 100, 114, Growth.CLASSIC), ObjectID.TREE_OAK_DEFAULT01),
    TUT2_TREE(tree(1570, 90, 110, Growth.CLASSIC).light(0, 0), ObjectID.TUT2_TREE, ObjectID.TUT2_TREE_NOOP),
    TUT2_TREE2(tree(1637, 118, 128, Growth.CLASSIC).light(0, 0), ObjectID.TUT2_TREE2, ObjectID.TUT2_TREE2_NOOP,
        ObjectID.GIM_TREE),
    TUT2_OAK(tree(1571, 100, 114, Growth.CLASSIC).light(0, 0), ObjectID.TUT2_OAK, ObjectID.TUT2_OAK_NOOP,
        ObjectID.GIM_OAKTREE),
    ZEP_TREE(tree(1570, 90, 110, Growth.CLASSIC).light(0, 0).colors(3470, 5665), ObjectID.ZEP_TREE),
    ZEP_TREE2(tree(1637, 118, 128, Growth.CLASSIC).light(0, 0).colors(3470, 5665), ObjectID.ZEP_TREE2,
        ObjectID.LEPRECHAUNTREE),
    ZEP_TREE3(tree(1637, 118, 128, Growth.CLASSIC).scale(100, 100, 100).light(0, 0), ObjectID.ZEP_TREE3),

    // Autumn foliage
    TREE_AUTUMN01(tree(1570, 90, 110, Growth.CLASSIC).colors(3470, 5665).textures(8, 211, 60, 212),
        ObjectID.TREE_AUTUMN01),
    TREE_AUTUMN02(tree(1570, 90, 110, Growth.CLASSIC).colors(3470, 5665).textures(8, 213, 60, 214),
        ObjectID.TREE_AUTUMN02),
    TREE2_AUTUMN01(tree(1637, 118, 128, Growth.CLASSIC).colors(3470, 5665).textures(8, 211, 60, 212),
        ObjectID.TREE2_AUTUMN01),
    TREE2_AUTUMN02(tree(1637, 118, 128, Growth.CLASSIC).colors(3470, 5665).textures(8, 213, 60, 214),
        ObjectID.TREE2_AUTUMN02),

    // Ordinary trees and an oak under the snow of Varrock's Christmas
    TREE_SNOW(snowy(1570, 90, 110, tree(55836, 91, 150, Growth.CLASSIC.snow(290))).light(25, 625),
        ObjectID.XMAS24_TREE01_SNOW01),
    ROUND_SNOW(snowy(1637, 118, 128, tree(55839, 110, 169, Growth.CLASSIC.snow(372))).light(30, 750),
        ObjectID.XMAS24_TREE02_SNOW01),
    OAK_SNOW(snowy(1571, 100, 114, tree(55838, 51, 89, Growth.CLASSIC.snow(435))).light(25, 625),
        ObjectID.XMAS24_OAKTREE01_SNOW01),

    // Willow, maple, yew and magic
    WILLOW(tree(8131, 204, 291, Growth.ROUND_WILLOW), ObjectID.WILLOWTREE),
    WILLOW_TREE2(tree(5528, 127, 208, Willow.LEANING).colors(5786, 8598)
        .withParts(tree(8137, 206, 291, Willow.LEANING_CROWN)), ObjectID.WILLOW_TREE2, ObjectID.WILLOW_TREE3),
    WILLOW_TREE4(tree(5530, 150, 260, Willow.FORKED).colors(5786, 8598)
        .withParts(tree(8137, 206, 291, Willow.FORKED_CROWN)), ObjectID.WILLOW_TREE4),
    MAPLE(Maple.tree(), ObjectID.MAPLETREE),
    MISC_DUMMY_MAPLETREE(Maple.tree().light(25, 0), ObjectID.MISC_DUMMY_MAPLETREE),
    YEW(tree(8157, 198, 320, Growth.FORKED), ObjectID.YEWTREE, ObjectID.YEWTREE_NOOP),
    MAGIC(tree(7978, 309, 537, Growth.MAGIC).roots(TreeRoots.MAGIC), ObjectID.MAGICTREE),
    YEWTREE_UPDATE2(tree(58699, 383, 585, Growth.COMPACT).light(10, 375), ObjectID.YEWTREE_UPDATE2),
    TREE_YEW_DEFAULT01(tree(8157, 198, 320, Growth.COMPACT).scale(140, 160, 140).colors(6682, 3470).textures(8, 90, 60, 89),
        ObjectID.TREE_YEW_DEFAULT01),

    // Evergreens, snow and cypress
    EVERGREEN(tree(1667, 150, 160, Growth.EVERGREEN).colors(3470, 5665), ObjectID.EVERGREEN),
    MAX_EVERGREEN(tree(1667, 150, 160, Growth.EVERGREEN).light(0, 0), ObjectID.MAX_EVERGREEN),
    EVERGREEN_LARGE(tree(1688, 150, 160, Growth.TALL_EVERGREEN).colors(3470, 5665), ObjectID.EVERGREEN_LARGE),
    EVERGREEN_VSNOWY_LARGE(tree(1614, 508, 462, Growth.TALL_EVERGREEN).colors(3470, 5665),
        ObjectID.EVERGREEN_VSNOWY_LARGE),
    EVERGREEN_SNOWY_LARGE(tree(1611, 492, 451, Growth.TALL_EVERGREEN).colors(3470, 5665), ObjectID.EVERGREEN_SNOWY_LARGE),
    EVERGREEN_VSNOWY(tree(1614, 508, 462, Growth.EVERGREEN).scale(85, 85, 85).colors(3470, 5665),
        ObjectID.EVERGREEN_VSNOWY),
    EVERGREEN_SNOWY(tree(1611, 492, 451, Growth.EVERGREEN).scale(85, 85, 85).colors(3470, 5665),
        ObjectID.EVERGREEN_SNOWY),
    XMAS22_EVERGREEN_SNOWY_LARGE(tree(1611, 492, 451, Growth.TALL_EVERGREEN).light(20, 500).colors(3470, 5665),
        ObjectID.XMAS22_EVERGREEN_SNOWY_LARGE),
    XMAS22_EVERGREEN_VSNOWY(tree(1614, 508, 462, Growth.EVERGREEN).scale(85, 85, 85).light(20, 500).colors(3470, 5665),
        ObjectID.XMAS22_EVERGREEN_VSNOWY),
    SNOWTREE1(tree(1681, 232, 277, Growth.TALL_EVERGREEN), ObjectID.SNOWTREE1),
    SNOWTREE2(tree(1682, 192, 244, Growth.TALL_EVERGREEN), ObjectID.SNOWTREE2),
    SNOWTREE3(tree(1683, 386, 494, Growth.TALL_EVERGREEN), ObjectID.SNOWTREE3),
    XMAS18_SNOWY_TREE(tree(1681, 232, 277, Growth.TALL_EVERGREEN).light(0, 0), ObjectID.XMAS18_SNOWY_TREE),
    REGICIDE_TREE_SMALL(tree(3944, 178, 242, Growth.EVERGREEN).scale(64, 84, 64).light(25, 625),
        ObjectID.REGICIDE_TREE_SMALL),
    REGICIDE_TREE_LARGE(tree(3944, 178, 242, Growth.TALL_EVERGREEN).light(25, 625), ObjectID.REGICIDE_TREE_LARGE),
    PINE(tree(16293, 310, 474, Growth.TALL_PINE).light(25, 250).colors(6819, 6554),
        ObjectID.FAIRY2_PINE_TREE_MEDIUM),
    SMALL_PINE(tree(16293, 310, 474, Growth.PINE).scale(85, 85, 85).light(25, 250).colors(6819, 6554),
        ObjectID.FAIRY2_PINE_TREE_SMALL),
    TREE_CYPRESS01_SHORT01(tree(52421, 964, 1149, Growth.PINE).scale(128, 96, 128).light(20, 375),
        ObjectID.TREE_CYPRESS01_SHORT01),
    TREE_CYPRESS01_MEDIUM01(tree(52421, 964, 1149, Growth.PINE).light(20, 375), ObjectID.TREE_CYPRESS01_MEDIUM01,
        ObjectID.TREE_CYPRESS01_MEDIUM01_WIDE),
    TREE_CYPRESS01_SMALL01(tree(52421, 964, 1149, Growth.PINE).scale(112, 128, 112).light(20, 375),
        ObjectID.TREE_CYPRESS01_SMALL01),

    // Regional broadleaf trees
    WESTERN_TREE(tree(41433, 716, 1044, Growth.BROAD), ObjectID.TREE_UPDATE_1),
    PRIF_TREE(tree(37886, 835, 1518, Growth.BROAD).light(15, 125), ObjectID.PRIF_TREE_NORMAL_1),
    PRIF_OUTSIDE_TREE_NORMAL_1(tree(37922, 716, 1254, Growth.BROAD).light(15, 125),
        ObjectID.PRIF_OUTSIDE_TREE_NORMAL_1),
    MAPLETREE_UPDATE(tree(41430, 563, 1074, Growth.BROAD), ObjectID.MAPLETREE_UPDATE),
    PRIF_MAPLETREE(tree(37832, 680, 1332, Growth.BROAD).light(15, 125), ObjectID.PRIF_MAPLETREE),
    PRIF_YEWTREE(tree(37895, 914, 1761, Growth.MATURE).light(15, 125), ObjectID.PRIF_YEWTREE),
    YEWTREE_UPDATE(tree(37895, 914, 1761, Growth.MATURE), ObjectID.YEWTREE_UPDATE),
    PRIF_MAGICTREE(tree(37893, 309, 503, Growth.MAGIC).light(15, 125).roots(TreeRoots.MAGIC),
        ObjectID.PRIF_MAGICTREE),
    SNP_BASIC_TREE_01_LOBBY(tree(41271, 716, 1044, Growth.BROAD).light(10, 250), ObjectID.SNP_BASIC_TREE_01_LOBBY),
    KEBOS_FARMING_GUILD_TREE_FANCY(tree(36493, 476, 743, Growth.PINE).light(0, 0),
        ObjectID.KEBOS_FARMING_GUILD_TREE_FANCY),
    KEBOS_FARMING_GUILD_TREE_FANCY2(tree(36502, 476, 711, Growth.PINE).light(0, 0),
        ObjectID.KEBOS_FARMING_GUILD_TREE_FANCY2),
    KEBOS_FARMING_GUILD_TREE_FANCY3(tree(36501, 467, 711, Growth.PINE).light(0, 0),
        ObjectID.KEBOS_FARMING_GUILD_TREE_FANCY3),
    KEBOS_FARMING_GUILD_TREE_NORMAL_01(tree(36500, 415, 562, Growth.BROAD).light(0, 0),
        ObjectID.KEBOS_FARMING_GUILD_TREE_NORMAL_01),

    // Jungle and Avium
    JUNGLE(tree(1701, 405, 308, Growth.SPARSE).colors(61, 16916, 49, 13840, 41, 4626), ObjectID.JUNGLETREE1),
    LEAFY(tree(1702, 352, 406, Growth.SPARSE), ObjectID.JUNGLETREE2),
    KARAMJA(tree(1701, 405, 308, Growth.SPARSE).colors(61, 15799, 49, 15923, 41, 6583),
        ObjectID.JUNGLETREE1_KARAMJA),
    KARAMJA_LEAFY(tree(1702, 352, 406, Growth.SPARSE).colors(6693, 6699), ObjectID.JUNGLETREE2_KARAMJA),
    KHARAZI_JUNGLE_TREE_LOGS(tree(1701, 405, 308, Growth.SLENDER).scale(164, 164, 164).light(40, 0).colors(61, 16916, 49, 13840, 41, 4626),
        ObjectID.KHARAZI_JUNGLE_TREE_LOGS, ObjectID.MM_BUSH_BIG_KHARAZI_JUNGLE_TREE_LOGS),
    KHARAZI_JUNGLE_TREE1(tree(1701, 405, 308, Growth.SPARSE).light(40, 0).colors(61, 16916, 49, 13840, 41, 4626),
        ObjectID.KHARAZI_JUNGLE_TREE1, ObjectID.MM_BUSH_KHARAZI_JUNGLE_TREE1),
    KHARAZI_JUNGLE_TREE2(tree(1702, 352, 406, Growth.SPARSE).light(0, 0), ObjectID.KHARAZI_JUNGLE_TREE2,
        ObjectID.MM_BUSH_KHARAZI_JUNGLE_TREE2),
    JUNGLETREE2_SHORT(tree(1702, 352, 406, Growth.SPARSE).scale(130, 115, 128), ObjectID.JUNGLETREE2_SHORT),
    JUNGLETREE2_BIG(tree(1702, 352, 406, Growth.SPARSE).scale(150, 150, 128), ObjectID.JUNGLETREE2_BIG),
    JUNGLETREE2BIG_KARAMJA(tree(1702, 352, 406, Growth.SPARSE).scale(170, 170, 170).colors(6693, 6699),
        ObjectID.JUNGLETREE2BIG_KARAMJA),
    AVIUM(tree(1701, 405, 308, Growth.SPARSE).scale(144, 128, 144).light(15, 375).colors(61, 14893, 49, 11825, 41, 5543),
        ObjectID.AVIUM_TREE_1),
    AVIUM_TALL(tree(1701, 405, 308, Growth.SPARSE).scale(128, 144, 128).light(15, 375).colors(61, 14893, 49, 11825, 41, 5543),
        ObjectID.AVIUM_TREE_2),
    AVIUM_DARK(tree(1701, 405, 308, Growth.SPARSE).light(15, 375).colors(61, 16916, 49, 13840, 41, 4626),
        ObjectID.AVIUM_TREE_DARK),
    // Only the trunk can start an acacia. Its upper object is checked in the scene.
    ACACIA(Varlamore.acacia(), ObjectID.AVIUM_ACACIA_1),

    // Whole palms only. Leave potted plants, low fans and trees split
    // across multiple floors native. Shake variants use different light.
    ISLAND_PALM_1(Palm.ISLAND.wild(58683, 1179, 1570), ObjectID.PALM_UPDATE01, ObjectID.CRAB_PALM_UPDATE01),
    ISLAND_PALM_2(Palm.ISLAND.wild(58684, 1179, 1569), ObjectID.PALM_UPDATE02, ObjectID.CRAB_PALM_UPDATE02),
    ISLAND_PALM_3(Palm.ISLAND.wild(58685, 1182, 1576), ObjectID.PALM_UPDATE03, ObjectID.CRAB_PALM_UPDATE03),
    TT_PALM_1(Palm.ISLAND.wild(58683, 1179, 1570).light(10, 375), ObjectID.TT_PALM_1),
    TT_PALM_2(Palm.ISLAND.wild(58684, 1179, 1569).light(10, 375), ObjectID.TT_PALM_2),
    TT_PALM_3(Palm.ISLAND.wild(58685, 1182, 1576).light(10, 375), ObjectID.TT_PALM_3),
    PALM(Palm.CLASSIC.wild(1612, 76, 76), ObjectID.PALM),
    PALM2(Palm.CLASSIC.wild(1575, 104, 96), ObjectID.PALM2),
    ARDRIGAL_PALM(Palm.CLASSIC.wild(1612, 76, 76).light(0, 0), ObjectID.ARDRIGAL_PALM_FULL,
        ObjectID.ARDRIGAL_PALM_EMPTY),
    TALL_PALM(Palm.CLASSIC.wild(44692, 875, 1000).light(40, 500), ObjectID.TREE_PALM01_ALIVE01),
    JUNGLE_PALM(Palm.JUNGLE.wild(1593, 205, 232).light(0, 0), ObjectID.KHARAZI_JUNGLE_PALM,
        ObjectID.MM_BUSH_JUNGLE_PALM, ObjectID.ZQQUEST_HIDYTREE),
    PALM_PLANT(Palm.JUNGLE.wild(1593, 205, 232), ObjectID.MEDPLANT),
    KARAMJA_PALM(Palm.JUNGLE.wild(1593, 205, 232).colors(6028, 6579, 22455, 15919), ObjectID.MEDPLANT_KARAMJA),
    SWAMP_PALM(Palm.JUNGLE.wild(1593, 205, 232).colors(6028, 21646, 22455, 29592), ObjectID.MEDPLANT_SWAMP),
    FAN_PALM_1(Palm.JUNGLE.wild(58690, 348, 513).light(20, 625), ObjectID.PLANT_TROPICAL_FAN02_SMALL),
    FAN_PALM_2(Palm.JUNGLE.wild(58691, 210, 306).light(20, 625), ObjectID.PLANT_TROPICAL_FAN02_MEDIUM),
    DEAL_PALM_1(Palm.deal(8069, 445, 454).roots(TreeRoots.PALM).withParts(Palm.deal(8075, 72, 120)),
        ObjectID.DEAL_PALM_1),
    DEAL_PALM_2(Palm.deal(8069, 445, 454).roots(TreeRoots.PALM), ObjectID.DEAL_PALM_2),
    DEAL_PALM_3(Palm.deal(8068, 435, 446).roots(TreeRoots.PALM), ObjectID.DEAL_PALM_3),

    // Auburn Valley. Keep stumps, map icons and all interactive redwood sections native.
    AUBURN_PINE(Varlamore.pine(1), ObjectID.TREE_PINE_BRACKENTOP01),
    AUBURN_PINE_SHORT(Varlamore.pine(2), ObjectID.TREE_PINE_BRACKENTOP02),
    AUBURN_PINE_HIGH_CROWN(Varlamore.pine(3), ObjectID.TREE_PINE_BRACKENTOP03),
    REDWOOD(Varlamore.redwood(190), ObjectID.TREE_REDWOOD_DEFAULT01),
    REDWOOD_TALL(Varlamore.redwood(200), ObjectID.TREE_REDWOOD_DEFAULT02),
    REDWOOD_SHORT(Varlamore.redwood(180), ObjectID.TREE_REDWOOD_DEFAULT03),

    // Hardwoods
    TEAK(tree(8902, 362, 436, Growth.SLENDER).light(20, 500).colors(3470, 9112), ObjectID.TEAKTREE),
    MISC_DUMMY_TEAKTREE(tree(8902, 362, 436, Growth.SLENDER).light(0, 0).colors(3470, 9112),
        ObjectID.MISC_DUMMY_TEAKTREE),
    PRIF_TEAKTREE(tree(37919, 416, 449, Growth.SLENDER).light(2, 125), ObjectID.PRIF_TEAKTREE),
    TEAKTREE_UPDATE(tree(37919, 416, 449, Growth.SLENDER), ObjectID.TEAKTREE_UPDATE),
    MAHOGANY(tree(8900, 251, 402, Growth.COMPACT).light(20, 500).colors(3470, 8070), ObjectID.MAHOGANYTREE),
    PRIF_MAHOGANYTREE(tree(37874, 324, 611, Growth.MATURE).light(15, 125), ObjectID.PRIF_MAHOGANYTREE),
    MAHOGANYTREE_UPDATE(tree(37874, 324, 611, Growth.MATURE), ObjectID.MAHOGANYTREE_UPDATE),
    JATOBA(tree(58659, 377, 443, Growth.FORKED).textures(8, 190, 60, 191), ObjectID.JATOBA_TREE),
    CAMPHOR(tree(58626, 243, 425, Growth.FORKED).textures(8, 194, 60, 195), ObjectID.CAMPHOR_TREE),
    IRONWOOD(Ironwood.tree(), ObjectID.IRONWOOD_TREE),
    ROSEWOOD(Rosewood.tree(), ObjectID.ROSEWOOD_TREE),

    ACHEY(tree(3448, 197, 403, Growth.BROAD).light(0, 0), ObjectID.ACHEY_TREE),

    ELEGANT(Courtyard.elegant(), ObjectID.FAI_VARROCK_COURTYARD_TREE_BASE),

    // Tropical trees and mangroves
    TROPICAL_FAN_1(Palm.FAN.wild(58687, 360, 582).light(20, 625), ObjectID.PLANT_TROPICAL_FAN01_SMALL),
    TROPICAL_FAN_2(Palm.FAN.wild(58688, 444, 717).light(20, 625), ObjectID.PLANT_TROPICAL_FAN01_MEDIUM),
    TROPICAL_FAN_3(Palm.FAN.wild(58689, 107, 142).light(20, 625), ObjectID.PLANT_TROPICAL_FAN01_LARGE),
    TLATI_TREE_SMALL01_DEFAULT01(tree(56629, 527, 944, Growth.FLAT).light(20, 375).roots(TreeRoots.TROPICAL),
        ObjectID.TLATI_TREE_SMALL01_DEFAULT01),
    TLATI_TREE_SMALL01_DEFAULT02(tree(56609, 416, 760, Growth.FLAT).light(20, 375).roots(TreeRoots.TROPICAL),
        ObjectID.TLATI_TREE_SMALL01_DEFAULT02),
    TLATI_TREE_SMALL01_DEFAULT03(tree(56607, 417, 753, Growth.FLAT).light(20, 375).roots(TreeRoots.TROPICAL),
        ObjectID.TLATI_TREE_SMALL01_DEFAULT03),
    TLATI_TREE_SMALL02_DEFAULT01(tree(56628, 574, 962, Growth.FLAT).light(20, 375).roots(TreeRoots.TROPICAL),
        ObjectID.TLATI_TREE_SMALL02_DEFAULT01),
    TLATI_TREE_SMALL02_DEFAULT02(tree(56627, 475, 798, Growth.FLAT).light(20, 375).roots(TreeRoots.TROPICAL),
        ObjectID.TLATI_TREE_SMALL02_DEFAULT02),
    TREE_MANGROVE01_DEFAULT01(tree(58679, 583, 1062, Foliage.TALL_MANGROVE), ObjectID.TREE_MANGROVE01_DEFAULT01),
    TREE_MANGROVE01_DEFAULT02(tree(58680, 585, 1064, Foliage.TALL_MANGROVE), ObjectID.TREE_MANGROVE01_DEFAULT02),
    TREE_MANGROVE02_DEFAULT01(tree(58681, 492, 907, Foliage.MANGROVE), ObjectID.TREE_MANGROVE02_DEFAULT01),
    TREE_MANGROVE02_DEFAULT02(tree(58682, 501, 927, Foliage.MANGROVE), ObjectID.TREE_MANGROVE02_DEFAULT02),

    // Darkwood
    DARKWOOD_TREE_DEFAULT02(tree(61089, 328, 489, Growth.DARK).light(10, 750), ObjectID.DARKWOOD_TREE_DEFAULT02),
    DARKWOOD_TREE_DEFAULT03(tree(61092, 331, 476, Growth.DARK).light(10, 750), ObjectID.DARKWOOD_TREE_DEFAULT03),
    DARKWOOD_TREE_DARK02(tree(61089, 328, 489, Growth.DARK).light(-20, 1125), ObjectID.DARKWOOD_TREE_DARK02),
    DARKWOOD_TREE_DARK03(tree(61092, 331, 476, Growth.DARK).light(-20, 1125), ObjectID.DARKWOOD_TREE_DARK03),
    DARKWOOD_TREE_DARKER02(tree(61089, 328, 489, Growth.DARK).light(-50, 1500), ObjectID.DARKWOOD_TREE_DARKER02),
    DARKWOOD_TREE_DARKER03(tree(61092, 331, 476, Growth.DARK).light(-50, 1500), ObjectID.DARKWOOD_TREE_DARKER03),
    DARKWOOD_TREE_BLACK02(tree(61089, 328, 489, Growth.DARK).light(-80, 1875), ObjectID.DARKWOOD_TREE_BLACK02),
    DARKWOOD_TREE_BLACK03(tree(61092, 331, 476, Growth.DARK).light(-80, 1875), ObjectID.DARKWOOD_TREE_BLACK03),

    // Hollow trees
    HOLLOW(tree(4146, 225, 345, Growth.HOLLOW).colors(7056, 13592, 6674, 10512), ObjectID.HOLLOW_TREE),
    HOLLOW_BIG(tree(4144, 225, 345, Growth.HOLLOW).colors(7056, 13592, 6674, 10512), ObjectID.HOLLOW_TREE_BIG),

    // Only these spirit trees have a separate continuous crown. House
    // variants with bare branches, ornaments or loose leaves stay native.
    SPIRIT(tree(8110, 290, 477, Foliage.SPIRIT).light(25, 0),
        ObjectID.SPIRITTREE_SMALL_1OP, ObjectID.SPIRITTREE_SMALL_2OPS,
        ObjectID.SPIRIT_TREE_FULLYGROWN, ObjectID.SPIRIT_TREE_CLAIMXP),
    SPIRIT_PRIF(tree(37872, 815, 1425, Foliage.PRIF_SPIRIT).light(25, 0),
        ObjectID.SPIRITTREE_PRIF_1OP, ObjectID.SPIRITTREE_PRIF_2OPS),
    HOUSE_SPIRIT(tree(32107, 288, 477, Foliage.SPIRIT).light(0, 0),
        ObjectID.POH_SPIRIT_TREE, ObjectID.POH_SPIRIT_RING);

    private static TreeModel snowy(int id, int vertices, int faces, TreeModel snow)
    {
        int[] colors = {6257, -27537, 6261, -27533, 6241, -27549, 127, -27533, 3470, 5665};
        return tree(id, vertices, faces, Growth.CLASSIC).colors(colors).textures(8, 127, 60, 128)
            .withParts(snow.colors(colors));
    }

    private static final Map<Integer, Crown> BY_ID = new HashMap<>();

    static
    {
        for (Crown crown : values())
        {
            for (int id : crown.objectIds)
            {
                BY_ID.put(id, crown);
            }
        }
    }

    private final TreeModel model;
    private final int[] objectIds;

    Crown(TreeModel model, int... objectIds)
    {
        this.model = model;
        this.objectIds = objectIds;
    }

    static Crown forObject(int id)
    {
        return BY_ID.get(id);
    }

    boolean appliesTo(GameObject tree)
    {
        switch (this)
        {
            case ACACIA:
                return Varlamore.savannah(tree.getWorldLocation());
            case AUBURN_PINE:
            case AUBURN_PINE_SHORT:
            case AUBURN_PINE_HIGH_CROWN:
            case REDWOOD:
            case REDWOOD_TALL:
            case REDWOOD_SHORT:
                return Varlamore.auburn(tree.getWorldLocation());
            default:
                return true;
        }
    }

    // Some trees continue in a second object on the floor above.
    int upperObject()
    {
        return this == ACACIA ? ObjectID.AVIUM_ACACIA_CANOPY_1
            : this == ELEGANT ? ObjectID.FAI_VARROCK_COURTYARD_TREE_TOP : -1;
    }

    boolean hasInnerLeaves()
    {
        return model.hasInnerLeaves();
    }

    boolean needsLeafSorting()
    {
        return model.needsLeafSorting();
    }

    boolean completeTree()
    {
        return model.completeTree();
    }

    TreeRoots terrain()
    {
        return model.terrain();
    }

    boolean isPalm()
    {
        return model.isPalm();
    }

    ModelData assemble(Client client, Autumn palette, TreeVisuals.Mode mode)
    {
        return model.assemble(client, palette, mode);
    }

    boolean needsOwnModel(GameObject tree, int quarterTurn, ModelData mesh)
    {
        return model.needsOwnModel(tree, quarterTurn, mesh);
    }

    Model light(ModelData mesh, int quarterTurn)
    {
        return model.light(mesh, quarterTurn);
    }

    Model ground(ModelData mesh, GameObject tree, int quarterTurn)
    {
        return model.ground(mesh, tree, quarterTurn);
    }
}
