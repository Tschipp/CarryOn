package tschipp.carryon.common.carry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import tschipp.carryon.Constants;
import tschipp.carryon.common.scripting.CarryOnScript;

import javax.annotation.Nullable;
import java.util.Optional;

public class CarryOnData {

    private CarryType type;
    private CompoundTag nbt;
    private boolean keyPressed = false;
    private CarryOnScript activeScript;
    private int selectedSlot = 0;

    public static final Codec<CarryOnData> CODEC = CompoundTag.CODEC.flatXmap(
            tag -> {
                try {
                    return DataResult.success(new CarryOnData(tag));
                } catch (Exception e) {
                    return DataResult.error(e::getMessage);
                }
            },
            carry -> {
                try {
                    return DataResult.success(carry.getNbt());
                } catch (Exception e) {
                    return DataResult.error(e::getMessage);
                }
            }
    );

    /**
     * Key under which Carry On 2.1.2 and older stored the carry data in the player NBT.
     * Only read for migrating old saves, never written anymore.
     */
    public static final String SERIALIZATION_KEY = "CarryOnData";

    public CarryOnData(CompoundTag data)
    {
        this.nbt = data;

        if(data.contains("type"))
        {
            try {
                this.type = CarryType.valueOf(data.getString("type"));
            } catch (IllegalArgumentException e) {
                Constants.LOG.error("Unknown carry type " + data.getString("type") + ", discarding carry data");
                this.type = CarryType.INVALID;
                this.nbt = new CompoundTag();
            }
        }
        else
            this.type = CarryType.INVALID;

        if(data.contains("keyPressed"))
            this.keyPressed = data.getBoolean("keyPressed");

        if(data.contains("activeScript"))
        {
            DataResult<CarryOnScript> res = CarryOnScript.CODEC.parse(NbtOps.INSTANCE, data.get("activeScript"));
            this.activeScript = res.resultOrPartial(s -> Constants.LOG.error("Failed to decode activeScript during CarryOnData deserialization, ignoring the script: " + s)).orElse(null);
            if(this.activeScript == null)
                this.nbt.remove("activeScript");
        }

        if(data.contains("selected"))
            this.selectedSlot = data.getInt("selected");

    }

    /**
     * Returns a copy of the underlying NBT. Modifying it does not change this object.
     */
    public CompoundTag getNbt()
    {
        return nbt.copy();
    }

    public CompoundTag getContentNbt()
    {
        if(type == CarryType.BLOCK && nbt.contains("block"))
            return nbt.getCompound("block");
        else if(type == CarryType.ENTITY && nbt.contains("entity"))
            return nbt.getCompound("entity");
        return null;
    }

    public void setBlock(BlockState state, @Nullable BlockEntity tile)
    {
        this.type = CarryType.BLOCK;
        this.nbt.putString("type", this.type.toString());

        if(state.hasProperty(BlockStateProperties.WATERLOGGED))
            state = state.setValue(BlockStateProperties.WATERLOGGED, false);

        CompoundTag stateData = NbtUtils.writeBlockState(state);
        nbt.put("block", stateData);

        if(tile != null)
        {
            CompoundTag tileData = tile.saveWithId();
            nbt.put("tile", tileData);
        }

        this.nbt.putInt("weight", computeBlockWeight());
    }

    public BlockState getBlock()
    {
        if(this.type != CarryType.BLOCK)
            throw new IllegalStateException("Called getBlock on data that contained " + this.type);

        return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), nbt.getCompound("block"));
    }

    @Nullable
    public BlockEntity getBlockEntity(BlockPos pos)
    {
        if(this.type != CarryType.BLOCK)
            throw new IllegalStateException("Called getBlockEntity on data that contained " + this.type);

        if(!nbt.contains("tile"))
            return null;

        return BlockEntity.loadStatic(pos, this.getBlock(), nbt.getCompound("tile"));
    }

    public void setEntity(Entity entity)
    {
        this.type = CarryType.ENTITY;
        this.nbt.putString("type", this.type.toString());
        CompoundTag entityData = new CompoundTag();
        entity.save(entityData);
        nbt.put("entity", entityData);
        this.nbt.putInt("weight", computeEntityWeight(entity));
    }

    public Entity getEntity(Level level)
    {
        if(this.type != CarryType.ENTITY)
            throw new IllegalStateException("Called getEntity on data that contained " + this.type);

        CompoundTag entityData = nbt.getCompound("entity");
        var optionalEntity = EntityType.create(entityData, level);
        if(optionalEntity.isPresent())
        {
            Entity entity = optionalEntity.get();
            //Restore saved health, so they are not healed after being recreated (tamed wolves)
            if(entity instanceof LivingEntity living && entityData.contains("Health", Tag.TAG_ANY_NUMERIC))
                living.setHealth(entityData.getFloat("Health"));
            return entity;
        }

        Constants.LOG.error("Called EntityType#create even though no entity data was present. Data: " + nbt.toString());
        this.clear();
        return new AreaEffectCloud(level, 0, 0, 0);
    }

    /**
     * How heavy the carried object is, used for the slowness level. Cached at pickup so the
     * entity doesn't have to be recreated every tick.
     */
    public int getWeight(Level level)
    {
        if(nbt.contains("weight"))
            return nbt.getInt("weight");

        // Data carried over from an older version, which didn't cache the weight
        if(this.type == CarryType.ENTITY)
            return computeEntityWeight(getEntity(level));
        if(this.type == CarryType.BLOCK)
            return computeBlockWeight();
        return 0;
    }

    private static int computeEntityWeight(Entity entity)
    {
        return (int) (entity.getBbHeight() * entity.getBbWidth());
    }

    private int computeBlockWeight()
    {
        return nbt.toString().length() / 500;
    }

    public Optional<CarryOnScript> getActiveScript()
    {
        if(activeScript == null)
            return Optional.empty();
        return Optional.of(activeScript);
    }

    public void setActiveScript(CarryOnScript script)
    {
        this.activeScript = script;
        if(script != null)
        {
            DataResult<Tag> res = CarryOnScript.CODEC.encodeStart(NbtOps.INSTANCE, script);
            Tag tag = res.getOrThrow(false, (s) -> {throw new RuntimeException("Failed to encode activeScript during CarryOnData serialization: " + s);});
            this.nbt.put("activeScript", tag);
        }
        else
            this.nbt.remove("activeScript");
    }

    public void setCarryingPlayer() {
        this.type = CarryType.PLAYER;
        this.nbt.putString("type", this.type.toString());
    }

    public boolean isCarrying()
    {
        return this.type != CarryType.INVALID;
    }

    public boolean isCarrying(CarryType type)
    {
        return this.type == type;
    }

    public boolean isKeyPressed() {return this.keyPressed;}

    public void setKeyPressed(boolean val) {
        this.keyPressed = val;
        this.nbt.putBoolean("keyPressed", val);
    }

    public void setSelected(int selectedSlot) {
        this.selectedSlot = selectedSlot;
        this.nbt.putInt("selected", selectedSlot);
    }

    public int getSelected() {
        return this.selectedSlot;
    }

    public void clear()
    {
        this.type = CarryType.INVALID;
        this.nbt = new CompoundTag();
        this.activeScript = null;
        // The key state belongs to the player, not the carried object
        this.nbt.putBoolean("keyPressed", this.keyPressed);
    }

    public CarryOnData clone()
    {
        return new CarryOnData(nbt.copy());
    }

    public int getTick()
    {
        if(!this.nbt.contains("tick"))
            return -1;
        return this.nbt.getInt("tick");
    }

    public void setTick(int tick)
    {
        this.nbt.putInt("tick", tick);
    }

    public enum CarryType {
        BLOCK,
        ENTITY,
        PLAYER,
        INVALID
    }
}
