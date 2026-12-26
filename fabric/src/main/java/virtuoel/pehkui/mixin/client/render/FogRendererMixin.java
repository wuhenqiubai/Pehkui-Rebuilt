package virtuoel.pehkui.mixin.client.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import virtuoel.pehkui.util.ScaleRenderUtils;
import virtuoel.pehkui.util.ScaleUtils;

@Mixin(FogRenderer.class)
public abstract class FogRendererMixin
{
	@ModifyExpressionValue(
		method = "setupFog(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/FogRenderer$FogMode;FZF)V",
		at = @At(value = "CONSTANT", args = "floatValue=96.0F")
	)
	private static float pehkui$setupFog$waterVisibility(float original, @Local(argsOnly = true) Camera camera)
	{
		if (camera.getFluidInCamera() != FogType.WATER)
		{
			return original;
		}

		final float scale = ScaleUtils.getWaterVisibilityScale(camera.getEntity(), ScaleRenderUtils.getTickDelta(Minecraft.getInstance()));

		return scale != 1.0F ? original * scale : original;
	}

	@WrapOperation(
		method = "setupFog(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/FogRenderer$FogMode;FZF)V",
		at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderFogStart(F)V")
	)
	private static void pehkui$setupFog$lavaFogStart(float value, Operation<Void> original, @Local(argsOnly = true) Camera camera)
	{
		original.call(modifyLavaFog(camera, value));
	}

	@WrapOperation(
		method = "setupFog(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/FogRenderer$FogMode;FZF)V",
		at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderFogEnd(F)V")
	)
	private static void pehkui$setupFog$lavaFogEnd(float value, Operation<Void> original, @Local(argsOnly = true) Camera camera)
	{
		original.call(modifyLavaFog(camera, value));
	}

	private static float modifyLavaFog(Camera camera, float value)
	{
		if (camera.getFluidInCamera() != FogType.LAVA)
		{
			return value;
		}

		final float scale = ScaleUtils.getLavaVisibilityScale(camera.getEntity(), ScaleRenderUtils.getTickDelta(Minecraft.getInstance()));

		return scale != 1.0F ? value * scale : value;
	}
}
