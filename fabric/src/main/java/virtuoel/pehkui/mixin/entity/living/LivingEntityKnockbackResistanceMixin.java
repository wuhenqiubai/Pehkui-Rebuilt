package virtuoel.pehkui.mixin.entity.living;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import virtuoel.pehkui.util.ScaleUtils;

@Mixin(LivingEntity.class)
public abstract class LivingEntityKnockbackResistanceMixin
{
	@ModifyExpressionValue(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
	private double pehkui$knockback$knockbackResistance(double original)
	{
		final float scale = ScaleUtils.getKnockbackResistanceScale((Entity) (Object) this);
		if (scale == 1.0F || scale <= 0.0F)
		{
			return original;
		}
		return 1.0D - (1.0D - original) / scale;
	}
}
