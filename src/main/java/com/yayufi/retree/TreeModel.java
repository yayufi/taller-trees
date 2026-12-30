package com.yayufi.retree;

import java.util.Arrays;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.Model;
import net.runelite.api.ModelData;

// Each mesh is copied before editing. A tree can have several meshes
// with independent native scales, colors and textures.
final class TreeModel
{
    interface Shape
    {
        boolean shape(ModelData data, int count);
    }

    private final int id;
    private final int vertices;
    private final int faces;
    private final Shape growth;
    private int scaleX = 128;
    private int scaleY = 128;
    private int scaleZ = 128;
    private int ambient = 15;
    private int contrast = 500;
    private int[] colors;
    private int[] textures;
    private TreeModel[] details;
    private TreeRoots roots;
    private boolean rebuilt;
    private int capFirst, capEnd, capTexture = -1;

    private TreeModel(int id, int vertices, int faces, Shape growth)
    {
        this.id = id;
        this.vertices = vertices;
        this.faces = faces;
        this.growth = growth;
    }

    static TreeModel tree(int id, int vertices, int faces, Shape growth)
    {
        return new TreeModel(id, vertices, faces, growth);
    }

    TreeModel scale(int x, int y, int z)
    {
        scaleX = x;
        scaleY = y;
        scaleZ = z;
        return this;
    }

    TreeModel light(int ambient, int contrast)
    {
        this.ambient = ambient;
        this.contrast = contrast;
        return this;
    }

    TreeModel colors(int... pairs)
    {
        colors = pairs;
        return this;
    }

    TreeModel textures(int... pairs)
    {
        textures = pairs;
        return this;
    }

    // Leaves between these vertices get a texture without gaps.
    TreeModel cap(int first, int end, int texture)
    {
        capFirst = first;
        capEnd = end;
        capTexture = texture;
        return this;
    }

    TreeModel withParts(TreeModel... parts)
    {
        details = parts;
        return this;
    }

    // A tree that keeps its trunk but gets new boughs of leaves.
    TreeModel rebuilt()
    {
        rebuilt = true;
        return this;
    }

    TreeModel roots(TreeRoots profile)
    {
        roots = profile;
        return this;
    }

    // Trees that replace the original follow the slope the way it did.
    // The rest stand over the original timber, which already does.
    TreeRoots terrain()
    {
        return roots != null ? roots
            : (growth instanceof Growth || isRebuilt()) && completeTree() ? TreeRoots.NATIVE : null;
    }

    boolean hasInnerLeaves()
    {
        return isRebuilt() || CanopyShade.profile(id) != null;
    }

    boolean needsLeafSorting()
    {
        // Overlapping lobes and skirts use cutout textures, even when
        // the model has no per-face alpha to trigger sorting in HD.
        return isRebuilt() || id == 1570 || id == 1637 || id == 1571;
    }

    boolean completeTree()
    {
        // Foliage requires the original timber. These pine and darkwood
        // models have additional game-owned meshes absent from our copy.
        return growth instanceof Varlamore || growth instanceof Courtyard || isRebuilt() || isPalm()
            || (growth instanceof Growth && id != 16293 && id != 61089 && id != 61092);
    }

    boolean isPalm()
    {
        return growth instanceof Palm;
    }

    private boolean isRebuilt()
    {
        return rebuilt || growth instanceof Willow;
    }

    ModelData shade(Client client, ModelData tree)
    {
        return CanopyShade.create(client, id, tree,
            growth instanceof Willow ? CanopyShade.WEEPING : CanopyShade.profile(id));
    }

    // Everything except the ground and the light. One mesh serves every
    // direction and slope, so a new tree never repeats the loading or shaping.
    ModelData assemble(Client client, Autumn palette, TreeVisuals.Mode mode)
    {
        ModelData copy = detached(client, palette);
        if (copy == null)
        {
            return null;
        }
        if (details != null)
        {
            // A missing branch, canopy or fern must leave the entire native
            // object visible. Light the assembled tree in its original order.
            ModelData[] parts = new ModelData[details.length + 1];
            ModelData inner = mode == TreeVisuals.Mode.GPU && CanopyShade.profile(id) != null
                ? shade(client, copy) : null;
            parts[0] = copy;
            int count = 1;
            int total = faces;
            for (TreeModel part : details)
            {
                // Layered renderers already draw the ground plants at this
                // exact size. A second copy would flicker against them.
                if (mode == TreeVisuals.Mode.LAYERED && part.growth == Varlamore.GROUND)
                {
                    continue;
                }
                ModelData data = part.detached(client, palette);
                if (data == null)
                {
                    return null;
                }
                parts[count++] = data;
                total += part.faces;
                if (mode == TreeVisuals.Mode.GPU && inner == null)
                {
                    inner = part.shade(client, data);
                }
            }
            if (id == Varlamore.ACACIA_TRUNK && !Varlamore.joinAcacia(copy, parts[1]))
            {
                return null;
            }
            if (inner != null)
            {
                parts = Arrays.copyOf(parts, count + 1);
                parts[count] = inner;
                ModelData shaded = mergeWithShade(client, parts, count);
                return shaded == null || shaded.getFaceCount() < total ? null : shaded;
            }
            ModelData merged = client.mergeModels(parts, count);
            return merged == null || merged.getFaceCount() != total ? null : merged;
        }
        ModelData inner = mode == TreeVisuals.Mode.GPU ? shade(client, copy) : null;
        return inner == null ? copy : mergeWithShade(client, new ModelData[]{copy, inner}, 1);
    }

    boolean needsOwnModel(GameObject tree, int quarterTurn, ModelData mesh)
    {
        TreeRoots profile = terrain();
        return profile != null && profile.needsOwnModel(tree, quarterTurn, mesh);
    }

    Model light(ModelData mesh, int quarterTurn)
    {
        return light(mesh, quarterTurn, ambient, contrast);
    }

    // Returns null while the ground under the tree is still loading.
    Model ground(ModelData mesh, GameObject tree, int quarterTurn)
    {
        ModelData copy = mesh.shallowCopy();
        if (copy == null || copy == mesh)
        {
            return null;
        }
        copy = copy.cloneVertices();
        return copy != null && copy != mesh && terrain().fit(tree, quarterTurn, copy)
            ? light(copy, quarterTurn) : null;
    }

    // The optional shade is always last. If the client can't combine it
    // with the complete tree, keep the same model as the unshaded path.
    static ModelData mergeWithShade(Client client, ModelData[] parts, int count)
    {
        int total = 0;
        for (int i = 0; i <= count; i++)
        {
            total += parts[i].getFaceCount();
        }
        ModelData merged = client.mergeModels(parts, count + 1);
        if (merged != null && merged.getFaceCount() == total)
        {
            return merged;
        }
        return count == 1 ? parts[0] : client.mergeModels(parts, count);
    }

    ModelData detached(Client client, Autumn palette)
    {
        boolean copyTextures = textures != null || palette != Autumn.NONE || id == 7978;
        ModelData source = client.loadModelData(id);
        if (source == null || source.getVerticesCount() != vertices || source.getFaceCount() != faces
            || (colors != null && source.getFaceColors() == null)
            || (copyTextures && source.getFaceTextures() == null))
        {
            return null;
        }

        // The original geometry and its clickbox belong to the game.
        ModelData copy = source.shallowCopy();
        if (copy == null || copy == source)
        {
            return null;
        }
        copy = copy.cloneVertices();
        if (copy == null || copy == source)
        {
            return null;
        }
        float[] x = copy.getVerticesX();
        float[] y = copy.getVerticesY();
        float[] z = copy.getVerticesZ();
        if (x == null || y == null || z == null || x.length < vertices || y.length < vertices || z.length < vertices
            || x == source.getVerticesX() || y == source.getVerticesY() || z == source.getVerticesZ()
            || !growth.shape(copy, vertices))
        {
            return null;
        }

        if (growth instanceof Growth)
        {
            Canopy.fill(id, copy);
        }
        if (colors != null)
        {
            copy = copy.cloneColors();
            if (copy == null || copy == source || copy.getFaceColors() == null
                || copy.getFaceColors().length < faces
                || copy.getFaceColors() == source.getFaceColors())
            {
                return null;
            }
            for (int i = 0; i < colors.length; i += 2)
            {
                copy.recolor((short) colors[i], (short) colors[i + 1]);
            }
        }
        if (copyTextures)
        {
            copy = copy.cloneTextures();
            if (copy == null || copy == source || copy.getFaceTextures() == null
                || copy.getFaceTextures().length < faces
                || copy.getFaceTextures() == source.getFaceTextures())
            {
                return null;
            }
            if (id == 7978)
            {
                Canopy.magic(copy);
            }
            for (int i = 0; textures != null && i < textures.length; i += 2)
            {
                copy.retexture((short) textures[i], (short) textures[i + 1]);
            }
            for (int i = 0; capTexture != -1 && i < faces; i++)
            {
                int corner = copy.getFaceIndices1()[i];
                if (corner >= capFirst && corner < capEnd)
                {
                    copy.getFaceTextures()[i] = (short) capTexture;
                }
            }
            palette.apply(copy);
        }
        if (scaleX != 128 || scaleY != 128 || scaleZ != 128)
        {
            copy.scale(scaleX, scaleY, scaleZ);
        }
        return copy;
    }

    static Model light(ModelData copy, int quarterTurn, int ambient, int contrast)
    {
        // The game rotates scenery before lighting. RuneLiteObjects rotate
        // afterwards, so apply the inverse quarter turn to our light vector.
        int lightX = ModelData.DEFAULT_X;
        int lightZ = ModelData.DEFAULT_Z;
        for (int i = 0; i < quarterTurn; i++)
        {
            int next = -lightZ;
            lightZ = lightX;
            lightX = next;
        }
        return copy.light(ModelData.DEFAULT_AMBIENT + ambient, ModelData.DEFAULT_CONTRAST + contrast,
            lightX, ModelData.DEFAULT_Y, lightZ);
    }
}
