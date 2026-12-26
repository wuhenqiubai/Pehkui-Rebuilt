package virtuoel.pehkui.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import virtuoel.pehkui.Pehkui;
import virtuoel.pehkui.api.PehkuiConfig;
import virtuoel.pehkui.api.ScaleOperations;
import virtuoel.pehkui.api.ScaleTypes;
import virtuoel.pehkui.command.PehkuiEntitySelectorOptions;
import virtuoel.pehkui.neoforge.network.PehkuiPacketHandler;
import virtuoel.pehkui.util.CommandUtils;
import virtuoel.pehkui.util.GravityChangerCompatibility;
import virtuoel.pehkui.util.ImmersivePortalsCompatibility;
import virtuoel.pehkui.util.MulticonnectCompatibility;
import virtuoel.pehkui.util.Platform;
import virtuoel.pehkui.util.VanillaScaleSyncBack;
import virtuoel.pehkui.neoforge.command.CommandUtilsImpl;
import virtuoel.pehkui.neoforge.platform.PlatformImpl;
import virtuoel.pehkui.neoforge.event.PehkuiEvents;

@Mod(Pehkui.MOD_ID)
public class PehkuiNeoForge
{
	public PehkuiNeoForge(final IEventBus modEventBus, final ModContainer modContainer)
	{
		Platform.setInstance(new PlatformImpl());

		ScaleTypes.INVALID.getClass();
		ScaleOperations.NOOP.getClass();

		modContainer.registerConfig(ModConfig.Type.CLIENT, PehkuiConfig.clientSpec);
		modContainer.registerConfig(ModConfig.Type.LOCAL, PehkuiConfig.commonSpec);
		modContainer.registerConfig(ModConfig.Type.SYNCED, PehkuiConfig.serverSpec);
		modEventBus.register(PehkuiConfig.class);

		CommandUtilsImpl.register(modEventBus);

		PehkuiEntitySelectorOptions.register();

		modEventBus.addListener(PehkuiPacketHandler::register);

		NeoForge.EVENT_BUS.register(this);
		NeoForge.EVENT_BUS.register(PehkuiEvents.class);

		VanillaScaleSyncBack.register();

		GravityChangerCompatibility.INSTANCE.getClass();
		ImmersivePortalsCompatibility.INSTANCE.getClass();
		MulticonnectCompatibility.INSTANCE.getClass();
	}

	@SubscribeEvent
	public void onRegisterCommands(RegisterCommandsEvent event)
	{
		CommandUtils.registerCommands(event.getDispatcher());
	}
}
