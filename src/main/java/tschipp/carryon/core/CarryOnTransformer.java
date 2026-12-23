package tschipp.carryon.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import net.minecraft.launchwrapper.IClassTransformer;
import net.minecraftforge.fml.relauncher.FMLLaunchHandler;
import net.minecraftforge.fml.relauncher.Side;

// This class must not use any Minecraft class directly, because it runs before they are loaded
public class CarryOnTransformer implements IClassTransformer
{
	private static final Logger LOGGER = LogManager.getLogger("Carry On");

	private static final String COMMON_HOOKS = "tschipp/carryon/hooks/CommonHooks";
	private static final String CLIENT_HOOKS = "tschipp/carryon/hooks/ClientHooks";

	private static final String ENTITY = "Lnet/minecraft/entity/Entity;";
	private static final String INVENTORY = "Lnet/minecraft/entity/player/InventoryPlayer;";
	private static final String MODEL = "Lnet/minecraft/client/model/ModelBiped;";

	private static final List<Patch> PATCHES = Arrays.asList(
			// Keeps items out of the slot that is locked while carrying
			new Patch("net.minecraft.entity.player.InventoryPlayer", "getFirstEmptyStack", "func_70447_i", "()I", false,
					code -> code.insert(returnIf(
							instructions(load(0), call(COMMON_HOOKS, "isSlotLocked", "(" + INVENTORY + ")Z")),
							instructions(load(0), call(COMMON_HOOKS, "getFirstEmptyUnlockedSlot", "(" + INVENTORY + ")I"), new InsnNode(Opcodes.IRETURN))))),

			// Prevents scrolling to another slot while carrying
			new Patch("net.minecraft.entity.player.InventoryPlayer", "changeCurrentItem", "func_70453_c", "(I)V", true,
					code -> code.insert(returnIf(
							instructions(load(0), call(COMMON_HOOKS, "isSlotLocked", "(" + INVENTORY + ")Z")),
							instructions(new InsnNode(Opcodes.RETURN))))),

			// Holds a carried player in front of the player carrying them
			new Patch("net.minecraft.entity.Entity", "updatePassenger", "func_184232_k", "(" + ENTITY + ")V", false,
					code -> code.insert(returnIf(
							instructions(load(0), load(1), call(COMMON_HOOKS, "positionPassenger", "(" + ENTITY + ENTITY + ")Z")),
							instructions(new InsnNode(Opcodes.RETURN))))),

			// Limits how far a carried player can turn
			new Patch("net.minecraft.entity.Entity", "applyOrientationToEntity", "func_184190_l", "(" + ENTITY + ")V", true,
					code -> code.insert(instructions(load(0), load(1), call(COMMON_HOOKS, "onPassengerTurned", "(" + ENTITY + ENTITY + ")V")))),

			// Arm pose while carrying. No local variables are read at the end of the method, as the verifier doesn't allow
			// it for every return in the class files of a normal installation.
			new Patch("net.minecraft.client.model.ModelBiped", "setRotationAngles", "func_78087_a", "(FFFFFF" + ENTITY + ")V", true, code ->
			{
				for (AbstractInsnNode instruction : code.toArray())
				{
					if (instruction.getOpcode() == Opcodes.RETURN)
						code.insertBefore(instruction, call(CLIENT_HOOKS, "endArmPose", "()V"));
				}
				code.insert(instructions(load(0), load(7), call(CLIENT_HOOKS, "beginArmPose", "(" + MODEL + ENTITY + ")V")));
			}));

	@Override
	public byte[] transform(String name, String transformedName, byte[] basicClass)
	{
		if (basicClass == null)
			return null;

		List<Patch> patches = new ArrayList<>();
		for (Patch patch : PATCHES)
		{
			if (patch.className.equals(transformedName))
				patches.add(patch);
		}

		if (patches.isEmpty())
			return basicClass;

		try
		{
			return apply(transformedName, patches, basicClass);
		}
		catch (Exception e)
		{
			LOGGER.error("Could not patch {}. Carrying things will not work correctly", transformedName, e);
			return basicClass;
		}
	}

	private static byte[] apply(String className, List<Patch> patches, byte[] basicClass)
	{
		ClassNode classNode = new ClassNode();
		new ClassReader(basicClass).accept(classNode, 0);

		List<String> applied = new ArrayList<>();
		for (Patch patch : patches)
		{
			MethodNode method = patch.findMethod(classNode);
			if (method != null)
			{
				patch.injection.accept(method.instructions);
				applied.add(patch.mcpName);
			}
			else if (!patch.clientOnly || FMLLaunchHandler.side() == Side.CLIENT)
				LOGGER.error("Could not find {} in {}. Carrying things will not work correctly", patch.mcpName, className);
		}

		if (applied.isEmpty())
			return basicClass;

		// The existing stack map frames stay valid. Recomputing them would load other game classes too early
		ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
		classNode.accept(writer);
		LOGGER.info("Patched {}: {}", className, String.join(", ", applied));
		return writer.toByteArray();
	}

	// Only for the start of a method, where the local variables are exactly the parameters and the frame is the initial one
	private static InsnList returnIf(InsnList condition, InsnList earlyReturn)
	{
		LabelNode resume = new LabelNode();
		InsnList list = new InsnList();
		list.add(condition);
		list.add(new JumpInsnNode(Opcodes.IFEQ, resume));
		list.add(earlyReturn);
		list.add(resume);
		list.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
		// Keeps this frame apart from one that may belong to the original first instruction
		list.add(new InsnNode(Opcodes.NOP));
		return list;
	}

	private static InsnList instructions(AbstractInsnNode... nodes)
	{
		InsnList list = new InsnList();
		for (AbstractInsnNode node : nodes)
			list.add(node);
		return list;
	}

	private static AbstractInsnNode load(int index)
	{
		return new VarInsnNode(Opcodes.ALOAD, index);
	}

	private static AbstractInsnNode call(String owner, String name, String desc)
	{
		return new MethodInsnNode(Opcodes.INVOKESTATIC, owner, name, desc, false);
	}

	private static class Patch
	{
		private final String className;
		private final String mcpName;
		private final String srgName;
		private final String desc;
		private final boolean clientOnly;
		private final Consumer<InsnList> injection;

		private Patch(String className, String mcpName, String srgName, String desc, boolean clientOnly, Consumer<InsnList> injection)
		{
			this.className = className;
			this.mcpName = mcpName;
			this.srgName = srgName;
			this.desc = desc;
			this.clientOnly = clientOnly;
			this.injection = injection;
		}

		private MethodNode findMethod(ClassNode classNode)
		{
			for (MethodNode method : classNode.methods)
			{
				if (method.desc.equals(this.desc) && (method.name.equals(this.mcpName) || method.name.equals(this.srgName)))
					return method;
			}
			return null;
		}
	}
}
