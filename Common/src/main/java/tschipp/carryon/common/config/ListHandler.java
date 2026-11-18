package tschipp.carryon.common.config;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;
import tschipp.carryon.Constants;
import tschipp.carryon.utils.StringHelper;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

public class ListHandler {

    // The lists are rebuilt whenever tags or the config are (re)loaded, which can happen on another thread.
    // They are replaced with fully built collections instead of being cleared and refilled in place.
    private static volatile Set<String> FORBIDDEN_TILES = new HashSet<>();
    private static volatile Set<String> FORBIDDEN_ENTITIES = new HashSet<>();
    private static volatile Set<String> ALLOWED_ENTITIES = new HashSet<>();
    private static volatile Set<String> ALLOWED_TILES = new HashSet<>();
    private static volatile Set<String> FORBIDDEN_STACKING = new HashSet<>();
    private static volatile Set<String> ALLOWED_STACKING = new HashSet<>();

    private static volatile List<TagKey<Block>> FORBIDDEN_TILES_TAGS = new ArrayList<>();
    private static volatile List<TagKey<EntityType<?>>> FORBIDDEN_ENTITIES_TAGS = new ArrayList<>();
    private static volatile List<TagKey<EntityType<?>>> ALLOWED_ENTITIES_TAGS = new ArrayList<>();
    private static volatile List<TagKey<Block>> ALLOWED_TILES_TAGS = new ArrayList<>();
    private static volatile List<TagKey<EntityType<?>>> FORBIDDEN_STACKING_TAGS = new ArrayList<>();
    private static volatile List<TagKey<EntityType<?>>> ALLOWED_STACKING_TAGS = new ArrayList<>();

    private static volatile Set<Property<?>> PROPERTY_EXCEPTION_CLASSES = new HashSet<>();

    // Blocks and entities that are known to crash the game, duplicate or delete items when picked up.
    // Unlike the config defaults, these also apply to existing configs. Concrete ids are in the carryon blacklist tags instead.
    private static final List<String> BUILTIN_FORBIDDEN_TILES = List.of(
            "littletiles:*", "snowrealmagic:*", "quarryplus:*", "fastpaintings:*", "yigd:*",
            "expandedstorage:*", "functionalstorage:*", "extended_drawers:*", "sophisticatedstorage:*",
            "copycats:*", "domum_ornamentum:*", "replication:*", "sgjourney:*", "butchersdelight:*",
            "modern_industrialization:*_cable", "modern_industrialization:item_pipe", "modern_industrialization:*_item_pipe",
            "modern_industrialization:fluid_pipe", "modern_industrialization:*_fluid_pipe"
    );
    private static final List<String> BUILTIN_FORBIDDEN_ENTITIES = List.of(
            "littletiles:*", "create:*", "swem:*", "toms_mobs:*", "connectiblechains:*", "coloreditemframes:*"
    );

    // Entries added by other mods (IMC). Kept separately, so they survive rebuilding the lists.
    private static final List<String> EXTRA_FORBIDDEN_TILES = new CopyOnWriteArrayList<>();
    private static final List<String> EXTRA_FORBIDDEN_ENTITIES = new CopyOnWriteArrayList<>();
    private static final List<String> EXTRA_ALLOWED_TILES = new CopyOnWriteArrayList<>();
    private static final List<String> EXTRA_ALLOWED_ENTITIES = new CopyOnWriteArrayList<>();
    private static final List<String> EXTRA_FORBIDDEN_STACKING = new CopyOnWriteArrayList<>();
    private static final List<String> EXTRA_ALLOWED_STACKING = new CopyOnWriteArrayList<>();

    public static boolean isPermitted(Block block)
    {
        if(Constants.COMMON_CONFIG.settings.useWhitelistBlocks)
            return doCheck(block, ALLOWED_TILES, ALLOWED_TILES_TAGS);
        else
            return !doCheck(block, FORBIDDEN_TILES, FORBIDDEN_TILES_TAGS);
    }

    public static boolean isPermitted(Entity entity)
    {
        if(Constants.COMMON_CONFIG.settings.useWhitelistEntities)
            return doCheck(entity, ALLOWED_ENTITIES, ALLOWED_ENTITIES_TAGS);
        else
            return !doCheck(entity, FORBIDDEN_ENTITIES, FORBIDDEN_ENTITIES_TAGS);
    }

    public static boolean isStackingPermitted(Entity entity)
    {
        if(Constants.COMMON_CONFIG.settings.useWhitelistStacking)
            return doCheck(entity, ALLOWED_STACKING, ALLOWED_STACKING_TAGS);
        else
            return !doCheck(entity, FORBIDDEN_STACKING, FORBIDDEN_STACKING_TAGS);
    }

    public static boolean isPropertyException(Property<?> prop)
    {
        return PROPERTY_EXCEPTION_CLASSES.contains(prop);
    }

    private static boolean doCheck(Block block, Set<String> regular, List<TagKey<Block>> tags)
    {
        String name = BuiltInRegistries.BLOCK.getKey(block).toString();
        if(regular.contains(name))
            return true;
        for(TagKey<Block> tag : tags)
            if(block.defaultBlockState().is(tag))
                return true;
        return false;
    }

    private static boolean doCheck(Entity entity, Set<String> regular, List<TagKey<EntityType<?>>> tags)
    {
        String name = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        if(regular.contains(name))
            return true;
        for(TagKey<EntityType<?>> tag : tags)
            if(entity.getType().is(tag))
                return true;
        return false;
    }

    public static void initConfigLists()
    {
        Map<ResourceLocation, TagKey<Block>> blocktags = BuiltInRegistries.BLOCK.getTagNames().collect(Collectors.toMap(t -> t.location(), t -> t));
        Map<ResourceLocation, TagKey<EntityType<?>>> entitytags = BuiltInRegistries.ENTITY_TYPE.getTagNames().collect(Collectors.toMap(t -> t.location(), t -> t));

        Set<String> forbiddenTiles = new HashSet<>();
        List<TagKey<Block>> forbiddenTilesTags = new ArrayList<>();
        List<String> forbidden = new ArrayList<>(List.of(Constants.COMMON_CONFIG.blacklist.forbiddenTiles));
        forbidden.add("#carryon:block_blacklist");
        forbidden.addAll(EXTRA_FORBIDDEN_TILES);
        if(Constants.COMMON_CONFIG.settings.useBuiltinBlacklist)
            forbidden.addAll(BUILTIN_FORBIDDEN_TILES);
        addWithWildcards(forbidden, forbiddenTiles, BuiltInRegistries.BLOCK, blocktags, forbiddenTilesTags);

        Set<String> forbiddenEntities = new HashSet<>();
        List<TagKey<EntityType<?>>> forbiddenEntitiesTags = new ArrayList<>();
        List<String> forbiddenEntity = new ArrayList<>(List.of(Constants.COMMON_CONFIG.blacklist.forbiddenEntities));
        forbiddenEntity.add("#carryon:entity_blacklist");
        forbiddenEntity.addAll(EXTRA_FORBIDDEN_ENTITIES);
        if(Constants.COMMON_CONFIG.settings.useBuiltinBlacklist)
            forbiddenEntity.addAll(BUILTIN_FORBIDDEN_ENTITIES);
        addWithWildcards(forbiddenEntity, forbiddenEntities, BuiltInRegistries.ENTITY_TYPE, entitytags, forbiddenEntitiesTags);

        Set<String> allowedEntities = new HashSet<>();
        List<TagKey<EntityType<?>>> allowedEntitiesTags = new ArrayList<>();
        List<String> allowedEntity = new ArrayList<>(List.of(Constants.COMMON_CONFIG.whitelist.allowedEntities));
        allowedEntity.add("#carryon:entity_whitelist");
        allowedEntity.addAll(EXTRA_ALLOWED_ENTITIES);
        addWithWildcards(allowedEntity, allowedEntities, BuiltInRegistries.ENTITY_TYPE, entitytags, allowedEntitiesTags);

        Set<String> allowedTiles = new HashSet<>();
        List<TagKey<Block>> allowedTilesTags = new ArrayList<>();
        List<String> allowedBlocks = new ArrayList<>(List.of(Constants.COMMON_CONFIG.whitelist.allowedBlocks));
        allowedBlocks.add("#carryon:block_whitelist");
        allowedBlocks.addAll(EXTRA_ALLOWED_TILES);
        addWithWildcards(allowedBlocks, allowedTiles, BuiltInRegistries.BLOCK, blocktags, allowedTilesTags);

        Set<String> forbiddenStacking = new HashSet<>();
        List<TagKey<EntityType<?>>> forbiddenStackingTags = new ArrayList<>();
        List<String> forbiddenStack = new ArrayList<>(List.of(Constants.COMMON_CONFIG.blacklist.forbiddenStacking));
        forbiddenStack.add("#carryon:stacking_blacklist");
        forbiddenStack.addAll(EXTRA_FORBIDDEN_STACKING);
        addWithWildcards(forbiddenStack, forbiddenStacking, BuiltInRegistries.ENTITY_TYPE, entitytags, forbiddenStackingTags);

        Set<String> allowedStacking = new HashSet<>();
        List<TagKey<EntityType<?>>> allowedStackingTags = new ArrayList<>();
        List<String> allowedStack = new ArrayList<>(List.of(Constants.COMMON_CONFIG.whitelist.allowedStacking));
        allowedStack.add("#carryon:stacking_whitelist");
        allowedStack.addAll(EXTRA_ALLOWED_STACKING);
        addWithWildcards(allowedStack, allowedStacking, BuiltInRegistries.ENTITY_TYPE, entitytags, allowedStackingTags);

        Set<Property<?>> propertyExceptions = new HashSet<>();
        for(String propString : Constants.COMMON_CONFIG.settings.placementStateExceptions)
        {
            if(!propString.contains("[") || !propString.contains("]"))
                continue;
            String name = propString.substring(0, propString.indexOf("["));
            String props = propString.substring(propString.indexOf("[") + 1, propString.indexOf("]"));
            Block blk = BuiltInRegistries.BLOCK.get(new ResourceLocation(name));
            for(String propName : props.split(",")) {
                for (Property<?> prop : blk.defaultBlockState().getProperties()) {
                    if (prop.getName().equals(propName))
                        propertyExceptions.add(prop);
                }
            }
        }

        FORBIDDEN_TILES = forbiddenTiles;
        FORBIDDEN_TILES_TAGS = forbiddenTilesTags;
        FORBIDDEN_ENTITIES = forbiddenEntities;
        FORBIDDEN_ENTITIES_TAGS = forbiddenEntitiesTags;
        ALLOWED_ENTITIES = allowedEntities;
        ALLOWED_ENTITIES_TAGS = allowedEntitiesTags;
        ALLOWED_TILES = allowedTiles;
        ALLOWED_TILES_TAGS = allowedTilesTags;
        FORBIDDEN_STACKING = forbiddenStacking;
        FORBIDDEN_STACKING_TAGS = forbiddenStackingTags;
        ALLOWED_STACKING = allowedStacking;
        ALLOWED_STACKING_TAGS = allowedStackingTags;
        PROPERTY_EXCEPTION_CLASSES = propertyExceptions;
    }

    private static <T> void addTag(String tag, Map<ResourceLocation, TagKey<T>> tagMap, List<TagKey<T>> tags) {
        String sub = tag.substring(1);
        TagKey<T> t = tagMap.get(new ResourceLocation(sub));
        if (t != null)
            tags.add(t);
    }

    private static <T> void addWithWildcards(List<String> entries, Set<String> toAddTo, Registry<T> registry, Map<ResourceLocation, TagKey<T>> tags, List<TagKey<T>> toAddTags) {

        ResourceLocation[] keys = registry.keySet().toArray(new ResourceLocation[0]);
        for (int i = 0; i < entries.size(); i++)
        {
            String curr = entries.get(i);
            if (!curr.startsWith("#"))
            {
                if (curr.contains("*"))
                {
                    String[] filter = curr.replace("*", ",").split(",");

                    for (ResourceLocation key : keys)
                    {

                        if (containsAll(key.toString(), filter))
                        {
                            toAddTo.add(key.toString());
                        }
                    }
                }
                else
                    toAddTo.add(curr);
            }
            else
                addTag(curr, tags, toAddTags);
        }
    }

    public static boolean containsAll(String str, String... strings)
    {
        return StringHelper.matchesWildcards(str, strings);
    }

    public static void addForbiddenTiles(String toAdd)
    {
        EXTRA_FORBIDDEN_TILES.add(toAdd);
        FORBIDDEN_TILES.add(toAdd);
    }

    public static void addForbiddenEntities(String toAdd)
    {
        EXTRA_FORBIDDEN_ENTITIES.add(toAdd);
        FORBIDDEN_ENTITIES.add(toAdd);
    }

    public static void addForbiddenStacking(String toAdd)
    {
        EXTRA_FORBIDDEN_STACKING.add(toAdd);
        FORBIDDEN_STACKING.add(toAdd);
    }

    public static void addAllowedTiles(String toAdd)
    {
        EXTRA_ALLOWED_TILES.add(toAdd);
        ALLOWED_TILES.add(toAdd);
    }

    public static void addAllowedEntities(String toAdd)
    {
        EXTRA_ALLOWED_ENTITIES.add(toAdd);
        ALLOWED_ENTITIES.add(toAdd);
    }

    public static void addAllowedStacking(String toAdd)
    {
        EXTRA_ALLOWED_STACKING.add(toAdd);
        ALLOWED_STACKING.add(toAdd);
    }

}
