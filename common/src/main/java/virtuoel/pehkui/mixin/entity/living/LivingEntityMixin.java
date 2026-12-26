package virtuoel.pehkui.mixin.entity.living;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import virtuoel.pehkui.util.Platform;
import virtuoel.pehkui.util.MulticonnectCompatibility;
import virtuoel.pehkui.util.PehkuiBlockStateExtensions;
import virtuoel.pehkui.util.PehkuiEntityExtensions;
import virtuoel.pehkui.util.ScaleUtils;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin
{
	@Unique BlockPos pehkui$initialClimbingPos = null;
	@Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(DDD)V", shift = Shift.AFTER))
	private void pehkui$tickMovement$minVelocity(CallbackInfo info, @Local Vec3 velocity)
	{
		final LivingEntity self = (LivingEntity) (Object) this;
		
		final float scale = ScaleUtils.getMotionScale(self);
		
		if (scale < 1.0F)
		{
			final double min = scale * MulticonnectCompatibility.INSTANCE.getProtocolDependentValue(ver -> ver <= 47, 0.005D, 0.003D);
			
			double vX = velocity.x;
			double vY = velocity.y;
			double vZ = velocity.z;
			
			if (Math.abs(vX) < min)
			{
				vX = 0.0D;
			}
			
			if (Math.abs(vY) < min)
			{
				vY = 0.0D;
			}
			
			if (Math.abs(vZ) < min)
			{
				vZ = 0.0D;
			}
			
			self.setDeltaMovement(vX, vY, vZ);
		}
	}
	
	@ModifyVariable(method = "getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F", at = @At("HEAD"), argsOnly = true)
	private float pehkui$applyArmorToDamage(float value, DamageSource source, float amount)
	{
		final Entity attacker = source.getEntity();
		final float attackScale = attacker == null ? 1.0F : ScaleUtils.getAttackScale(attacker);
		final float defenseScale = ScaleUtils.getDefenseScale((Entity) (Object) this);
		
		if (attackScale != 1.0F || defenseScale != 1.0F)
		{
			value = attackScale * value / defenseScale;
		}
		
		return value;
	}
	
	@ModifyReturnValue(method = "getMaxHealth", at = @At("RETURN"))
	private float pehkui$getMaxHealth(float original)
	{
		final float scale = ScaleUtils.getHealthScale((Entity) (Object) this);
		
		return scale != 1.0F ? original * scale : original;
	}
	
	@ModifyReturnValue(method = "getVisibilityPercent", at = @At("RETURN"))
	private double pehkui$getAttackDistanceScalingFactor(double original)
	{
		final float scale = ScaleUtils.getVisibilityScale((Entity) (Object) this);
		
		return scale != 1.0F ? original * scale : original;
	}
	
	@ModifyReturnValue(method = "handleOnClimbable(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"))
	private Vec3 pehkui$applyClimbingSpeed(Vec3 original)
	{
		final LivingEntity self = (LivingEntity) (Object) this;
		
		if (!self.onClimbable())
		{
			return original;
		}
		
		final float width = ScaleUtils.getBoundingBoxWidthScale(self);
		
		if (width > 1.0F)
		{
			final AABB bounds = self.getBoundingBox();
			
			final double halfUnscaledXLength = (bounds.getXsize() / width) / 2.0D;
			final int minX = Mth.floor(bounds.minX + halfUnscaledXLength);
			final int maxX = Mth.floor(bounds.maxX - halfUnscaledXLength);
			
			final int minY = Mth.floor(bounds.minY);
			
			final double halfUnscaledZLength = (bounds.getZsize() / width) / 2.0D;
			final int minZ = Mth.floor(bounds.minZ + halfUnscaledZLength);
			final int maxZ = Mth.floor(bounds.maxZ - halfUnscaledZLength);
			
			final Level world = self.level();
			
			for (final BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, minY, maxZ))
			{
				if (((PehkuiBlockStateExtensions) world.getBlockState(pos)).pehkui_getBlock() instanceof ScaffoldingBlock)
				{
					return new Vec3(original.x, Math.max(self.getDeltaMovement().y, -0.15D), original.z);
				}
			}
		}
		
		return original;
	}
	
	@WrapOperation(method = "pushEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
	private AABB pehkui$tickCramming$getBoundingBox(LivingEntity obj, Operation<AABB> original)
	{
		final AABB bounds = original.call(obj);
		
		final float interactionWidth = ScaleUtils.getInteractionBoxWidthScale(obj);
		final float interactionHeight = ScaleUtils.getInteractionBoxHeightScale(obj);
		
		if (interactionWidth != 1.0F || interactionHeight != 1.0F)
		{
			final double scaledXLength = bounds.getXsize() * 0.5D * (interactionWidth - 1.0F);
			final double scaledYLength = bounds.getYsize() * 0.5D * (interactionHeight - 1.0F);
			final double scaledZLength = bounds.getZsize() * 0.5D * (interactionWidth - 1.0F);
			
			return bounds.inflate(scaledXLength, scaledYLength, scaledZLength);
		}
		
		return bounds;
	}

	@ModifyArg(method = "createWitherRose", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
	private Entity pehkui$onKilledBy$spawnEntity(Entity entity)
	{
		ScaleUtils.setScaleOfDrop(entity, (Entity) (Object) this);

		return entity;
	}

	// 26.3 起 drop 由 Player 下移到 LivingEntity，且第 3 参由 boolean 变为 Prediction
	// （Player.drop(ItemStack, boolean) 已删除）。故该注入从 PlayerEntityMixin 迁到这里。
	@Inject(at = @At("RETURN"), method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;")
	private void pehkui$dropItem(ItemStack stack, boolean thrownFromHand, Prediction prediction, CallbackInfoReturnable<ItemEntity> info)
	{
		final ItemEntity entity = info.getReturnValue();

		if (entity != null)
		{
			ScaleUtils.setScaleOfDrop(entity, (Entity) (Object) this);

			final float scale = ScaleUtils.getEyeHeightScale((Entity) (Object) this);

			if (scale != 1.0F)
			{
				final Vec3 pos = entity.position();

				entity.setPos(pos.x, pos.y + ((1.0F - scale) * 0.3D), pos.z);
			}
		}
	}

	@ModifyExpressionValue(method = "dealDefaultKnockback(Lnet/minecraft/world/damagesource/DamageSource;FZ)V", at = @At(value = "CONSTANT", args = "doubleValue=0.4000000059604645D"))
	private double pehkui$damage$knockback(double value, DamageSource source, float amount)
	{
		final float scale = ScaleUtils.getKnockbackScale(source.getEntity());

		return scale != 1.0F ? scale * value : value;
	}

	// 26.3 起 blockedByItem 增加第 4 个参数 boolean
	@ModifyExpressionValue(method = "blockedByItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;FZ)V", at = @At(value = "CONSTANT", args = "doubleValue=0.5D"))
	private double pehkui$knockback$knockback(double value, LivingEntity target)
	{
		final float scale = ScaleUtils.getKnockbackScale((Entity) (Object) this);

		return scale != 1.0F ? scale * value : value;
	}

	@ModifyArg(method = "calculateEntityAnimation(Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;updateWalkAnimation(F)V"))
	private float pehkui$updateLimbs(float value)
	{
		return ScaleUtils.modifyLimbDistance(value, (LivingEntity) (Object) this);
	}

	@ModifyArg(method = "getPassengerRidingPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getPassengerAttachmentPoint(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/EntityDimensions;F)Lnet/minecraft/world/phys/Vec3;"))
	private float pehkui$getPassengerRidingPos$getPassengerAttachmentPos(float value)
	{
		final float scale = ScaleUtils.getBoundingBoxHeightScale((Entity) (Object) this);
		return scale == 1.0F ? value : value * scale;
	}

	@ModifyReturnValue(method = "getDimensions(Lnet/minecraft/world/entity/Pose;)Lnet/minecraft/world/entity/EntityDimensions;", at = @At("RETURN"))
	private EntityDimensions pehkui$getDimensions(EntityDimensions original, @Local(argsOnly = true) Pose pose)
	{
		final LivingEntity self = (LivingEntity) (Object) this;
		final float vanillaScale = ScaleUtils.getVanillaScale(self);

		if (vanillaScale != 1.0F && Platform.INSTANCE.getApplyVanillaScale() && pose != Pose.SLEEPING && !original.fixed())
		{
			// vanilla 已把原版 scale 属性应用到 getDimensions（getDefaultDimensions(pose).scale(getScale())），
			// 而 Pehkui 的 BASE 已折入原版 scale，这里抵消以避免双重叠加
			original = original.scale(1.0F / vanillaScale, 1.0F / vanillaScale);
		}

		return ScaleUtils.getScaledDimensions(original, self, pose);
	}

	@ModifyReturnValue(method = "getJumpPower(F)F", at = @At("RETURN"))
	private float pehkui$getJumpPower(float original)
	{
		final float scale = ScaleUtils.getJumpHeightScale((Entity) (Object) this);

		return scale != 1.0F ? original * scale : original;
	}

	@ModifyReturnValue(method = "onClimbable()Z", at = @At("RETURN"))
	private boolean pehkui$isClimbing(boolean original)
	{
		final LivingEntity self = (LivingEntity) (Object) this;

		if (pehkui$initialClimbingPos != null || original || self.isSpectator())
		{
			return original;
		}

		final float width = ScaleUtils.getBoundingBoxWidthScale(self);

		if (width > 1.0F)
		{
			final AABB bounds = self.getBoundingBox();

			final double halfUnscaledXLength = (bounds.getXsize() / width) / 2.0D;
			final int minX = Mth.floor(bounds.minX + halfUnscaledXLength);
			final int maxX = Mth.floor(bounds.maxX - halfUnscaledXLength);

			final int minY = Mth.floor(bounds.minY);

			final double halfUnscaledZLength = (bounds.getZsize() / width) / 2.0D;
			final int minZ = Mth.floor(bounds.minZ + halfUnscaledZLength);
			final int maxZ = Mth.floor(bounds.maxZ - halfUnscaledZLength);

			pehkui$initialClimbingPos = self.blockPosition();

			for (final BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, minY, maxZ))
			{
				((PehkuiEntityExtensions) self).pehkui_setPosDirectly(pos);
				if (self.onClimbable())
				{
					return true;
				}
			}

			((PehkuiEntityExtensions) self).pehkui_setPosDirectly(pehkui$initialClimbingPos);
			pehkui$initialClimbingPos = null;
		}

		return original;
	}

	@ModifyReturnValue(method = "getAttackRangeWith(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/component/AttackRange;", at = @At("RETURN"))
	private AttackRange pehkui$getAttackRangeWith(AttackRange original)
	{
		final float scale = ScaleUtils.getEntityReachScale((Entity) (Object) this);

		return scale != 1.0F ? ScaleUtils.scaleAttackRange(original, scale) : original;
	}

	@ModifyExpressionValue(method = "handleRelativeFrictionAndCalculateMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getFrictionInfluencedSpeed(F)F"))
	private float pehkui$moveRelative$walkingSpeed(float original)
	{
		if (!((LivingEntity) (Object) this).onGround())
		{
			return original;
		}

		final float scale = ScaleUtils.getWalkingSpeedScale((Entity) (Object) this);

		return scale != 1.0F ? scale * original : original;
	}

	@ModifyArg(method = "travelInWater(Lnet/minecraft/world/phys/Vec3;DZD)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V"), index = 0)
	private float pehkui$travelInWater$swimmingSpeed(float speed)
	{
		final float scale = ScaleUtils.getSwimmingSpeedScale((Entity) (Object) this);

		return scale != 1.0F ? speed * scale : speed;
	}

	@ModifyArg(method = "travelInLava(Lnet/minecraft/world/phys/Vec3;DZD)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V"), index = 0)
	private float pehkui$travelInLava$lavaSwimmingSpeed(float speed)
	{
		final float scale = ScaleUtils.getLavaSwimmingSpeedScale((Entity) (Object) this);

		return scale != 1.0F ? speed * scale : speed;
	}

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

	@ModifyExpressionValue(method = "getArmorValue()I", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
	private double pehkui$getArmorValue$armor(double original)
	{
		final float scale = ScaleUtils.getArmorScale((Entity) (Object) this);

		if (scale == 1.0F)
		{
			return original;
		}

		// CombatRules 用 Mth.clamp(..., 0.2 * armor, 20)，护甲超过 100 时下界高于上界会算出异常值
		return Math.min(original * scale, CombatRules.MAX_ARMOR / CombatRules.MIN_ARMOR_RATIO);
	}
}
