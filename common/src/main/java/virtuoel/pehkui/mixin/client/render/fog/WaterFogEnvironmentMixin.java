package virtuoel.pehkui.mixin.client.render.fog;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.WaterFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import virtuoel.pehkui.util.ScaleUtils;

@Mixin(WaterFogEnvironment.class)
public abstract class WaterFogEnvironmentMixin
{
	@Inject(method = "setupFog(Lnet/minecraft/client/renderer/fog/FogData;Lnet/minecraft/client/Camera;Lnet/minecraft/client/multiplayer/ClientLevel;FLnet/minecraft/client/DeltaTracker;)V", at = @At("RETURN"))
	private void pehkui$setupFog$waterVisibility(final FogData fog, final Camera camera, final ClientLevel level, final float renderDistance, final DeltaTracker deltaTracker, final CallbackInfo info)
	{
		final float scale = ScaleUtils.getWaterVisibilityScale(camera.entity(), deltaTracker.getGameTimeDeltaPartialTick(false));

		if (scale != 1.0F)
		{
			fog.environmentalEnd *= scale;
			fog.skyEnd *= scale;
			fog.cloudEnd *= scale;
		}
	}
}
