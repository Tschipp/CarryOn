package tschipp.carryon.common.command;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import tschipp.carryon.Constants;
import tschipp.carryon.client.modeloverride.ModelOverride;
import tschipp.carryon.client.modeloverride.ModelOverrideHandler;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnData.CarryType;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.common.carry.PlacementHandler;
import tschipp.carryon.common.pickupcondition.PickupCondition;
import tschipp.carryon.common.pickupcondition.PickupConditionHandler;

public class CommandCarryOn extends CommandBase
{
	@Override
	public String getName()
	{
		return "carryon";
	}

	@Override
	public String getUsage(ICommandSender sender)
	{
		return isOperator(sender) ? "/carryon <debug|clear [player]|place [player]>" : "/carryon <debug|clear>";
	}

	@Override
	public boolean checkPermission(MinecraftServer server, ICommandSender sender)
	{
		return true;
	}

	private static boolean isOperator(ICommandSender sender)
	{
		return sender.canUseCommand(2, "carryon");
	}

	@Override
	public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException
	{
		String mode = args.length == 0 ? "" : args[0];
		if (mode.equals("debug") && args.length == 1)
			handleDebug(sender, getCommandSenderAsPlayer(sender));
		else if (mode.equals("clear") && args.length == 1)
			handleClear(sender, Collections.singletonList(getCommandSenderAsPlayer(sender)));
		else if (mode.equals("clear") && args.length == 2)
			handleClear(sender, getTargets(server, sender, args[1]));
		else if (mode.equals("place") && args.length <= 2)
			handlePlace(sender, getTargets(server, sender, args.length == 2 ? args[1] : null));
		else
			throw new WrongUsageException(this.getUsage(sender));
	}

	private static List<EntityPlayerMP> getTargets(MinecraftServer server, ICommandSender sender, @Nullable String target) throws CommandException
	{
		if (!isOperator(sender))
			throw new CommandException("commands.generic.permission");

		return target == null ? Collections.singletonList(getCommandSenderAsPlayer(sender)) : getPlayers(server, sender, target);
	}

	private static void handleDebug(ICommandSender sender, EntityPlayerMP player)
	{
		CarryOnData carry = CarryOnDataManager.getCarryData(player);
		if (carry.isCarrying(CarryType.BLOCK))
		{
			IBlockState state = carry.getBlock();
			log(sender, "Block: " + state.getBlock());
			log(sender, "BlockState: " + state);
			log(sender, "NBT: " + carry.getNbt());

			Optional<ModelOverride> override = ModelOverrideHandler.getModelOverride(state, carry.getTileNbt());
			if (override.isPresent())
				log(sender, "Override Model: " + override.get().getRenderObject());

			Optional<PickupCondition> condition = PickupConditionHandler.getPickupCondition(state);
			if (condition.isPresent())
				log(sender, "Custom Pickup Condition: " + condition.get().getCondition());
		}
		else if (carry.isCarrying(CarryType.ENTITY))
		{
			Entity entity = carry.getEntity(player.world);
			log(sender, "Entity: " + entity);
			log(sender, "Entity Name: " + carry.getContentNbt().getString("id"));
			log(sender, "NBT: " + carry.getNbt());

			Optional<PickupCondition> condition = entity == null ? Optional.empty() : PickupConditionHandler.getPickupCondition(entity);
			if (condition.isPresent())
				log(sender, "Custom Pickup Condition: " + condition.get().getCondition());
		}
		else if (carry.isCarrying(CarryType.PLAYER))
			log(sender, "Carrying Player.");
	}

	private void handleClear(ICommandSender sender, List<EntityPlayerMP> players)
	{
		int cleared = 0;
		for (EntityPlayerMP player : players)
		{
			if (!CarryOnDataManager.isCarrying(player))
				continue;

			PlacementHandler.stopCarrying(player);
			cleared++;
		}

		notifyCommandListener(sender, this, "Cleared " + cleared + (cleared == 1 ? " Item!" : " Items!"));
	}

	private void handlePlace(ICommandSender sender, List<EntityPlayerMP> players)
	{
		int placed = 0;
		for (EntityPlayerMP player : players)
		{
			if (CarryOnDataManager.isCarrying(player) && PlacementHandler.placeCarried(player))
				placed++;
		}

		notifyCommandListener(sender, this, "Placed " + placed + (placed == 1 ? " Item!" : " Items!"));
	}

	private static void log(ICommandSender sender, String toLog)
	{
		sender.sendMessage(new TextComponentString(toLog));
		Constants.LOG.info(toLog);
	}

	@Override
	public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos)
	{
		if (args.length == 1)
			return getListOfStringsMatchingLastWord(args, isOperator(sender) ? Arrays.asList("debug", "clear", "place") : Arrays.asList("debug", "clear"));
		if (args.length == 2 && !args[0].equals("debug") && isOperator(sender))
			return getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames());
		return Collections.emptyList();
	}

	@Override
	public boolean isUsernameIndex(String[] args, int index)
	{
		return index == 1;
	}
}
