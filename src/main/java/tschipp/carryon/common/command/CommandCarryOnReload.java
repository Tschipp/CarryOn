package tschipp.carryon.common.command;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import tschipp.carryon.common.config.CarryOnConfig;
import tschipp.carryon.common.scripting.ScriptReader;

public class CommandCarryOnReload extends CommandBase
{
	@Override
	public String getName()
	{
		return "reloadscripts";
	}

	@Override
	public String getUsage(ICommandSender sender)
	{
		return "/reloadscripts";
	}

	@Override
	public int getRequiredPermissionLevel()
	{
		return 2;
	}

	@Override
	public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException
	{
		if (CarryOnConfig.settings.useScripts)
		{
			ScriptReader.reloadScripts();
			sender.sendMessage(new TextComponentString("Successfully reloaded scripts!"));
		}
		else
			sender.sendMessage(new TextComponentString("To use custom Carry On scripts, enable them in the config!"));
	}
}
