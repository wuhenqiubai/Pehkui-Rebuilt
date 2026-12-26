package virtuoel.pehkui.neoforge.command;

import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import virtuoel.pehkui.Pehkui;
import virtuoel.pehkui.util.CommandUtils;

public class CommandUtilsImpl
{
	private static final DeferredRegister<SerializableArgument.Type<?>> COMMAND_ARGUMENT_TYPES = DeferredRegister.create(Registries.COMMAND_ARGUMENT_TYPE, Pehkui.MOD_ID);

	public static void register(final IEventBus modEventBus)
	{
		CommandUtils.registerArgumentTypes((id, argument) -> COMMAND_ARGUMENT_TYPES.register(id.getPath(), () -> argument.type()));
		COMMAND_ARGUMENT_TYPES.register(modEventBus);
	}
}
