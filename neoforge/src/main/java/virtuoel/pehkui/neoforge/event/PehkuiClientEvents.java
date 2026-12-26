package virtuoel.pehkui.neoforge.event;

import net.minecraft.world.level.material.FogType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import virtuoel.pehkui.util.ScaleUtils;

public class PehkuiClientEvents
{
	@SubscribeEvent
	public static void onRenderFog(final ViewportEvent.RenderFog event)
	{
		final FogType type = event.getType();

		if (type == FogType.WATER)
		{
			final float scale = ScaleUtils.getWaterVisibilityScale(event.getCamera().getEntity(), (float) event.getPartialTick());

			if (scale != 1.0F)
			{
				event.scaleFarPlaneDistance(scale);
				event.setCanceled(true);
			}
		}
		else if (type == FogType.LAVA)
		{
			final float scale = ScaleUtils.getLavaVisibilityScale(event.getCamera().getEntity(), (float) event.getPartialTick());

			if (scale != 1.0F)
			{
				event.scaleNearPlaneDistance(scale);
				event.scaleFarPlaneDistance(scale);
				event.setCanceled(true);
			}
		}
	}
}
