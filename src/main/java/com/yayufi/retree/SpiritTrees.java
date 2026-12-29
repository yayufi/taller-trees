package com.yayufi.retree;

import java.util.Map;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.ObjectComposition;
import net.runelite.api.gameval.ObjectID;

final class SpiritTrees
{
    private static final Set<Integer> MATURE = Set.of(
        ObjectID.SPIRIT_TREE_FULLYGROWN, ObjectID.SPIRIT_TREE_CLAIMXP);

    // The scene keeps the parent ID as the tree grows or a quest changes.
    // Only the live forms for that specific parent can receive a crown.
    private static final Map<Integer, Set<Integer>> LIVE_FORMS = Map.of(
        ObjectID.SPIRITTREE_SMALL, Set.of(ObjectID.SPIRITTREE_SMALL_1OP, ObjectID.SPIRITTREE_SMALL_2OPS),
        ObjectID.SPIRITTREE_PRIF, Set.of(ObjectID.SPIRITTREE_PRIF_1OP, ObjectID.SPIRITTREE_PRIF_2OPS),
        ObjectID.FARMING_SPIRIT_TREE_PATCH_1, MATURE,
        ObjectID.FARMING_SPIRIT_TREE_PATCH_2, MATURE,
        ObjectID.FARMING_SPIRIT_TREE_PATCH_3, MATURE,
        ObjectID.FARMING_SPIRIT_TREE_PATCH_4, MATURE,
        ObjectID.FARMING_SPIRIT_TREE_PATCH_5, MATURE);

    private SpiritTrees()
    {
    }

    static boolean isHouseTree(int id)
    {
        return id == ObjectID.POH_SPIRIT_TREE || id == ObjectID.POH_SPIRIT_RING;
    }

    static boolean hasForms(int id)
    {
        return LIVE_FORMS.containsKey(id);
    }

    static Crown currentCrown(Client client, int id)
    {
        Set<Integer> forms = LIVE_FORMS.get(id);
        if (forms == null)
        {
            return null;
        }
        ObjectComposition parent = client.getObjectDefinition(id);
        if (parent == null || parent.getImpostorIds() == null)
        {
            return null;
        }
        ObjectComposition current = parent.getImpostor();
        if (current == null || !forms.contains(current.getId()))
        {
            return null;
        }
        return Crown.forObject(current.getId());
    }
}
