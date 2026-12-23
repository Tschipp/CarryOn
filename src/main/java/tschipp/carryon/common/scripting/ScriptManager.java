package tschipp.carryon.common.scripting;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.google.common.collect.ImmutableMap;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import tschipp.carryon.common.config.CarryOnConfig;
import tschipp.carryon.common.config.ListHandler;
import tschipp.carryon.common.scripting.CarryOnScript.ScriptObjectBlock;
import tschipp.carryon.common.scripting.CarryOnScript.ScriptObjectEntity;

public class ScriptManager
{
	public static final List<CarryOnScript> SCRIPTS = new ArrayList<>();

	private static final ImmutableMap<String, Material> MATERIALS = ImmutableMap.<String, Material>builder()
			.put("air", Material.AIR)
			.put("anvil", Material.ANVIL)
			.put("barrier", Material.BARRIER)
			.put("cactus", Material.CACTUS)
			.put("cake", Material.CAKE)
			.put("carpet", Material.CARPET)
			.put("circuits", Material.CIRCUITS)
			.put("clay", Material.CLAY)
			.put("cloth", Material.CLOTH)
			.put("coral", Material.CORAL)
			.put("dragon_egg", Material.DRAGON_EGG)
			.put("fire", Material.FIRE)
			.put("glass", Material.GLASS)
			.put("gourd", Material.GOURD)
			.put("grass", Material.GRASS)
			.put("ground", Material.GROUND)
			.put("ice", Material.ICE)
			.put("iron", Material.IRON)
			.put("lava", Material.LAVA)
			.put("leaves", Material.LEAVES)
			.put("packed_ice", Material.PACKED_ICE)
			.put("piston", Material.PISTON)
			.put("plants", Material.PLANTS)
			.put("portal", Material.PORTAL)
			.put("redstone_light", Material.REDSTONE_LIGHT)
			.put("rock", Material.ROCK)
			.put("sand", Material.SAND)
			.put("snow", Material.SNOW)
			.put("sponge", Material.SPONGE)
			.put("structure_void", Material.STRUCTURE_VOID)
			.put("tnt", Material.TNT)
			.put("vine", Material.VINE)
			.put("water", Material.WATER)
			.put("web", Material.WEB)
			.put("wood", Material.WOOD)
			.build();

	public static Optional<CarryOnScript> inspectBlock(IBlockState state, World world, BlockPos pos, NBTTagCompound tag)
	{
		if (!CarryOnConfig.settings.useScripts)
			return Optional.empty();

		float hardness = state.getBlockHardness(world, pos);
		float resistance = state.getBlock().getExplosionResistance(null);

		for (CarryOnScript script : SCRIPTS)
		{
			if (script.isBlock() && matchesAll(script, state, hardness, resistance, tag))
				return Optional.of(script);
		}

		return Optional.empty();
	}

	public static Optional<CarryOnScript> inspectEntity(Entity entity, boolean permitted)
	{
		if (!CarryOnConfig.settings.useScripts)
			return Optional.empty();

		// Players couldn't be picked up when legacy scripts were written
		boolean allowLegacy = permitted && !(entity instanceof EntityPlayer);
		float health = entity instanceof EntityLivingBase ? ((EntityLivingBase) entity).getHealth() : 0.0F;
		NBTTagCompound tag = entity.writeToNBT(new NBTTagCompound());

		for (CarryOnScript script : SCRIPTS)
		{
			if (script.isEntity() && (allowLegacy || !script.legacy) && matchesAll(script, entity, health, tag))
				return Optional.of(script);
		}

		return Optional.empty();
	}

	private static boolean matchesAll(CarryOnScript script, Entity entity, float health, NBTTagCompound tag)
	{
		ScriptObjectEntity scEntity = script.scriptObject.entity;

		boolean matchname = scEntity.typeNameEntity == null || scEntity.typeNameEntity.toString().equals(ListHandler.getName(entity));
		boolean matchheight = scEntity.typeHeight.matches(entity.height);
		boolean matchwidth = scEntity.typeWidth.matches(entity.width);
		boolean matchhealth = scEntity.typeHealth.matches(health);
		boolean matchnbt = scEntity.typeEntityTag.matches(tag);

		return matchname && matchheight && matchwidth && matchhealth && matchnbt;
	}

	private static boolean matchesAll(CarryOnScript script, IBlockState state, float hardness, float resistance, NBTTagCompound nbt)
	{
		ScriptObjectBlock scBlock = script.scriptObject.block;

		boolean matchblock = scBlock.typeNameBlock.isEmpty() || state.getBlock() == Block.getBlockFromName(scBlock.typeNameBlock);
		boolean matchmeta = scBlock.typeMeta.matches(state.getBlock().getMetaFromState(state));
		boolean matchmaterial = scBlock.typeMaterial.isEmpty() || state.getMaterial() == MATERIALS.get(scBlock.typeMaterial);
		boolean matchhardness = scBlock.typeHardness.matches(hardness);
		boolean matchresistance = scBlock.typeResistance.matches(resistance);
		boolean matchnbt = scBlock.typeBlockTag.matches(nbt);

		return matchnbt && matchblock && matchmeta && matchmaterial && matchhardness && matchresistance;
	}
}
