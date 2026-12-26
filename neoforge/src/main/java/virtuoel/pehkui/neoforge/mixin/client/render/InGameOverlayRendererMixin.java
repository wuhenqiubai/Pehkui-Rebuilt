package virtuoel.pehkui.neoforge.mixin.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.extract.LevelExtractor;
import virtuoel.pehkui.util.ScaleUtils;

@Mixin(LevelExtractor.class)
public abstract class InGameOverlayRendererMixin
{
	@ModifyExpressionValue(method = "extractPlayerState", at = @At(value = "CONSTANT", args = "floatValue=0.1F"))
	private static float pehkui$getInWallBlockState$offset(float value)
	{
		final LocalPlayer player = Minecraft.getInstance().player;

		if (player == null)
		{
			return value;
		}

		final float scale = ScaleUtils.getEyeHeightScale(player);

		return scale != 1.0F ? value * scale : value;
	}
}
