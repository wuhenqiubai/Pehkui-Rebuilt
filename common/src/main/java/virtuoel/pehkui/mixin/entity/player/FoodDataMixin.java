package virtuoel.pehkui.mixin.entity.player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import virtuoel.pehkui.util.ScaleUtils;

@Mixin(FoodData.class)
public abstract class FoodDataMixin
{
	@ModifyArg(method = "tick(Lnet/minecraft/world/entity/player/Player;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;addExhaustion(F)V", ordinal = 0), index = 0)
	private float pehkui$tick$hungerDrain(float value, @Local(argsOnly = true) Player player)
	{
		return pehkui$scaleExhaustion(value, player);
	}

	@ModifyArg(method = "tick(Lnet/minecraft/world/entity/player/Player;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;addExhaustion(F)V", ordinal = 1), index = 0)
	private float pehkui$tick$hungerDrainSlow(float value, @Local(argsOnly = true) Player player)
	{
		return pehkui$scaleExhaustion(value, player);
	}

	@Unique
	private static float pehkui$scaleExhaustion(float value, Player player)
	{
		final float scale = ScaleUtils.getHungerDrainScale(player);

		return scale != 1.0F ? value * scale : value;
	}
}
