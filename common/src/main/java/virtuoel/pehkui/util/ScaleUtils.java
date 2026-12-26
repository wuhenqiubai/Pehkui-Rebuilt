package virtuoel.pehkui.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import virtuoel.pehkui.api.ScaleData;
import virtuoel.pehkui.api.ScaleModifier;
import virtuoel.pehkui.api.ScaleRegistries;
import virtuoel.pehkui.api.ScaleType;
import virtuoel.pehkui.api.ScaleTypes;
import virtuoel.pehkui.network.ScalePayload;

public class ScaleUtils
{
	public static void tickScale(ScaleData data)
	{
		final ScaleType type = data.getScaleType();
		
		// 事件类型按平台而异（Fabric 为 Event、NeoForge 为 Collection），经 Platform 转发。
		// 取到局部变量：这是每 tick 每 scale type 的热路径，避免反复读 volatile 的 INSTANCE。
		final Platform platform = Platform.INSTANCE;

		platform.invokePreTick(type, data);
		data.tick();
		platform.invokePostTick(type, data);
	}
	
	public static void loadAverageScales(Entity target, Entity source, Entity... sources)
	{
		ScaleData scaleData;
		for (ScaleType type : ScaleRegistries.SCALE_TYPES.values())
		{
			scaleData = type.getScaleData(target);
			
			ScaleData[] scales = new ScaleData[sources.length];
			
			for (int i = 0; i < sources.length; i++)
			{
				scales[i] = type.getScaleData(sources[i]);
			}
			
			scaleData.averagedFromScales(type.getScaleData(source), scales);
		}
	}
	
	public static void loadScaleOnRespawn(Entity target, Entity source, boolean alive)
	{
		if (alive || Platform.INSTANCE.getKeepAllScalesOnRespawn())
		{
			loadScale(target, source);
			return;
		}
		
		final List<? extends String> keptScales = Platform.INSTANCE.getScalesKeptOnRespawn();
		
		ScaleType type;
		ScaleData sourceData;
		ScaleData targetData;
		SortedSet<ScaleModifier> targetModifiers;
		for (final Map.Entry<ResourceLocation, ScaleType> entry : ScaleRegistries.SCALE_TYPES.entrySet())
		{
			type = entry.getValue();
			sourceData = type.getScaleData(source);
			
			if (sourceData.shouldPersist() || keptScales.contains(entry.getKey().toString()))
			{
				targetData = type.getScaleData(target);
				targetData.fromScale(sourceData);
				
				targetModifiers = targetData.getBaseValueModifiers();
				targetModifiers.clear();
				targetModifiers.addAll(sourceData.getBaseValueModifiers());
			}
		}
	}
	
	public static void loadScale(Entity target, Entity source)
	{
		for (ScaleType type : ScaleRegistries.SCALE_TYPES.values())
		{
			type.getScaleData(target).fromScale(type.getScaleData(source));
		}
	}
	
	public static final double DEFAULT_MAXIMUM_REACH_BELOW_1_17 = 32.0D * 16.0D / 4.0D;
	
	public static final float DEFAULT_MINIMUM_POSITIVE_SCALE = 0x1P-96F;
	public static final float DEFAULT_MAXIMUM_POSITIVE_SCALE = 0x1P32F;
	
	public static float modifyLimbDistance(float value, Entity entity)
	{
		final float scale = getMotionScale(entity);
		
		return divideClamped(value, scale);
	}
	
	public static float divideClamped(float dividend, float divisor)
	{
		return divideClamped(dividend, divisor, DEFAULT_MINIMUM_POSITIVE_SCALE, DEFAULT_MAXIMUM_POSITIVE_SCALE);
	}
	
	public static float divideClamped(float dividend, float divisor, float minLimit, float maxLimit)
	{
		if (divisor == 1.0F)
		{
			return dividend;
		}
		
		final float ret = dividend / divisor;
		
		if (ret == Float.POSITIVE_INFINITY)
		{
			return maxLimit;
		}
		else if (ret == Float.NEGATIVE_INFINITY)
		{
			return -maxLimit;
		}
		else if (ret > minLimit || ret < -minLimit)
		{
			return ret;
		}
		
		return ret < 0 ? -minLimit : minLimit;
	}
	
	public static float setScaleOfDrop(Entity entity, Entity source)
	{
		return setScaleOnSpawn(entity, getDropScale(source));
	}
	
	public static float setScaleOfProjectile(Entity entity, Entity source)
	{
		return setScaleOnSpawn(entity, getProjectileScale(source));
	}
	
	public static float setScaleOnSpawn(Entity entity, float scale)
	{
		if (scale != 1.0F)
		{
			ScaleTypes.BASE.getScaleData(entity).setScale(scale);
		}
		
		return scale;
	}
	
	public static CompoundTag buildScaleNbtFromPacketByteBuf(FriendlyByteBuf buffer)
	{
		final CompoundTag scaleData = new CompoundTag();
		
		final float scale = buffer.readFloat();
		final float prevScale = buffer.readFloat();
		final float fromScale = buffer.readFloat();
		final float toScale = buffer.readFloat();
		final int scaleTicks = buffer.readInt();
		final int totalScaleTicks = buffer.readInt();
		
		scaleData.putFloat("scale", scale);
		scaleData.putFloat("previous", prevScale);
		scaleData.putFloat("initial", fromScale);
		scaleData.putFloat("target", toScale);
		scaleData.putInt("ticks", scaleTicks);
		scaleData.putInt("total_ticks", totalScaleTicks);
		
		final int baseModifierCount = buffer.readInt();
		
		if (baseModifierCount != 0)
		{
			final ListTag modifiers = new ListTag();
			
			for (int i = 0; i < baseModifierCount; i++)
			{
				modifiers.add(NbtOps.INSTANCE.createString(buffer.readUtf(32767)));
			}
			
			scaleData.put("baseValueModifiers", modifiers);
		}
		
		final byte persistent = buffer.readByte();
		
		if (persistent != -1)
		{
			scaleData.putBoolean("persistent", persistent == 1);
		}
		
		if (buffer.readBoolean())
		{
			scaleData.put("easing", NbtOps.INSTANCE.createString(buffer.readUtf(32767)));
		}
		
		return scaleData;
	}
	
	public static void syncScalesIfNeeded(Entity entity, Consumer<Packet<?>> packetSender)
	{
		if (((PehkuiEntityExtensions) entity).pehkui_shouldSyncScales())
		{
			syncScales(entity, packetSender, ScaleData::shouldSync, true);
			((PehkuiEntityExtensions) entity).pehkui_setShouldSyncScales(false);
		}
	}
	
	public static void syncScalesOnTrackingStart(Entity entity, ServerGamePacketListenerImpl handler)
	{
		syncScales(entity, p -> ReflectionUtils.sendPacket(handler, p), ScaleUtils::hasScaleDataChanged, false);
	}
	
	private static boolean hasScaleDataChanged(final ScaleData scaleData)
	{
		return !scaleData.hasDefaultValues();
	}
	
	// fabric / neoforge 原生都支持 payload 系统，恒视为已加载
	private static final boolean NETWORKING_API_LOADED = true;
	
	private static final ThreadLocal<Collection<ScaleData>> SYNCED_SCALE_DATA = ThreadLocal.withInitial(ArrayList::new);
	
	public static void syncScales(Entity entity, Consumer<Packet<?>> packetSender, Predicate<ScaleData> condition, boolean unmark)
	{
		final Collection<ScaleData> syncedScales = SYNCED_SCALE_DATA.get();
		
		for (final ScaleData scaleData : ((PehkuiEntityExtensions) entity).pehkui_getScales().values())
		{
			if (scaleData != null && condition.test(scaleData))
			{
				syncedScales.add(scaleData);
				
				if (unmark)
				{
					scaleData.markForSync(false);
				}
			}
		}
		
		if (!syncedScales.isEmpty())
		{
			if (NETWORKING_API_LOADED)
			{
				packetSender.accept(Platform.INSTANCE.createClientboundPacket(new ScalePayload(entity, syncedScales)));
			}
			
			syncedScales.clear();
		}
	}
	
	public static Vec3 getEyePos(final Entity entity)
	{
		return getEyePos(entity, Direction.DOWN);
	}
	
	public static Vec3 getEyePos(final Player entity)
	{
		return getEyePos(entity, GravityChangerCompatibility.INSTANCE.getGravityDirection(entity));
	}
	
	public static Vec3 getEyePos(final Entity entity, final Direction gravity)
	{
		final double offsetX = entity.getEyeHeight() * -gravity.getStepX();
		final double offsetY = entity.getEyeHeight() * -gravity.getStepY();
		final double offsetZ = entity.getEyeHeight() * -gravity.getStepZ();
		final double footXCoord = entity.position().x();
		final double footYCoord = entity.position().y();
		final double footZCoord = entity.position().z();
		final double headXCoord = footXCoord + offsetX;
		final double headYCoord = footYCoord + offsetY;
		final double headZCoord = footZCoord + offsetZ;
		
		return new Vec3(headXCoord, headYCoord, headZCoord);
	}
	
	public static double getBlockXOffset(BlockPos pos, Player player)
	{
		final int blockCoord = pos.getX();
		final Direction gravity = GravityChangerCompatibility.INSTANCE.getGravityDirection(player);
		final double offset = player.getEyeHeight() * -gravity.getStepX();
		final double footCoord = player.position().x();
		final double headCoord = footCoord + offset;
		final int headCoordFloored = Mth.floor(headCoord);
		
		if (headCoordFloored == blockCoord)
		{
			return footCoord - (double) headCoordFloored;
		}
		else if (headCoordFloored > blockCoord)
		{
			return 1.0F - offset;
		}
		
		return -offset;
	}
	
	public static double getBlockYOffset(BlockPos pos, Player player)
	{
		final int blockCoord = pos.getY();
		final Direction gravity = GravityChangerCompatibility.INSTANCE.getGravityDirection(player);
		final double offset = player.getEyeHeight() * -gravity.getStepY();
		final double footCoord = player.position().y();
		final double headCoord = footCoord + offset;
		final int headCoordFloored = Mth.floor(headCoord);
		
		if (headCoordFloored == blockCoord)
		{
			return footCoord - (double) headCoordFloored;
		}
		else if (headCoordFloored > blockCoord)
		{
			return 1.0F - offset;
		}
		
		return -offset;
	}
	
	public static double getBlockZOffset(BlockPos pos, Player player)
	{
		final int blockCoord = pos.getZ();
		final Direction gravity = GravityChangerCompatibility.INSTANCE.getGravityDirection(player);
		final double offset = player.getEyeHeight() * -gravity.getStepZ();
		final double footCoord = player.position().z();
		final double headCoord = footCoord + offset;
		final int headCoordFloored = Mth.floor(headCoord);
		
		if (headCoordFloored == blockCoord)
		{
			return footCoord - (double) headCoordFloored;
		}
		else if (headCoordFloored > blockCoord)
		{
			return 1.0F - offset;
		}
		
		return -offset;
	}
	
	/**
	 * 统一计算缩放后的 EntityDimensions。
	 *
	 * <p>不能简单地 original.scale(w, h)：那会连带把 eyeHeight 也乘上 heightScale，
	 * 导致 pehkui:eye_height 无法脱离 hitbox 独立设置。这里改为先 scale 宽高，
	 * 再用 eyeHeightScale 单独设眼高。
	 */
	public static EntityDimensions getScaledDimensions(EntityDimensions original, Entity entity)
	{
		return getScaledDimensions(original, entity, entity.getPose());
	}

	public static EntityDimensions getScaledDimensions(EntityDimensions original, Entity entity, Pose pose)
	{
		final float widthScale = getBoundingBoxWidthScale(entity);
		final float heightScale = getBoundingBoxHeightScale(entity);
		float eyeHeightScale = getEyeHeightScale(entity);

		if (pose == Pose.CROUCHING)
		{
			eyeHeightScale *= getSneakingEyeHeightScale(entity);
		}

		if (widthScale == 1.0F && heightScale == 1.0F && eyeHeightScale == 1.0F)
		{
			return original;
		}

		final EntityDimensions scaled = original.scale(widthScale, heightScale);

		// fixed() 的尺寸按 scale() 的约定完全不参与缩放，眼高同样不动；
		// 睡眠姿势下原版眼高另有语义，沿用上游 compat1204minus 的处理，不缩放
		if (original.fixed())
		{
			// DragonMine Z 在 NeoForge 的 EntityEvent.Size 里把玩家尺寸换成
			// EntityDimensions.fixed(...)，于是上面那句 scale() 变成 no-op —— hitbox 与眼高
			// 一起失效（两者同在这个对象里）。此处对它显式构造缩放后的尺寸。
			// 仅在装了 dragonminez 且开关打开时生效，避免改变原版 fixed 的既有语义。
			if (Platform.INSTANCE.getDragonMineZCompat() && Platform.INSTANCE.isModLoaded("dragonminez"))
			{
				return EntityDimensions.fixed(
					ReflectionUtils.getDimensionsWidth(original) * widthScale,
					ReflectionUtils.getDimensionsHeight(original) * heightScale
				).withEyeHeight(original.eyeHeight() * eyeHeightScale);
			}

			return scaled;
		}

		if (pose == Pose.SLEEPING)
		{
			return scaled;
		}

		return scaled.withEyeHeight(original.eyeHeight() * eyeHeightScale);
	}

	/**
	 * 原版 minecraft:scale 属性值（非 LivingEntity 恒为 1）。
	 */
	public static float getVanillaScale(Entity entity)
	{
		return entity instanceof LivingEntity living ? living.getScale() : 1.0F;
	}
	
	public static float getEyeHeightScale(Entity entity)
	{
		return getEyeHeightScale(entity, 1.0F);
	}
	
	public static float getEyeHeightScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.EYE_HEIGHT, tickDelta);
	}

	public static float getSneakingEyeHeightScale(Entity entity)
	{
		return getSneakingEyeHeightScale(entity, 1.0F);
	}

	public static float getSneakingEyeHeightScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.SNEAKING_EYE_HEIGHT, tickDelta);
	}
	
	public static float getThirdPersonScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.THIRD_PERSON, tickDelta);
	}
	
	public static float getModelWidthScale(Entity entity)
	{
		return getModelWidthScale(entity, 1.0F);
	}
	
	public static float getModelWidthScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.MODEL_WIDTH, tickDelta);
	}
	
	public static float getModelHeightScale(Entity entity)
	{
		return getModelHeightScale(entity, 1.0F);
	}
	
	public static float getModelHeightScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.MODEL_HEIGHT, tickDelta);
	}
	
	public static float getBoundingBoxWidthScale(Entity entity)
	{
		return getBoundingBoxWidthScale(entity, 1.0F);
	}
	
	public static float getBoundingBoxWidthScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.HITBOX_WIDTH, tickDelta);
	}
	
	public static float getBoundingBoxHeightScale(Entity entity)
	{
		return getBoundingBoxHeightScale(entity, 1.0F);
	}
	
	public static float getBoundingBoxHeightScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.HITBOX_HEIGHT, tickDelta);
	}
	
	public static float getInteractionBoxWidthScale(Entity entity)
	{
		return getInteractionBoxWidthScale(entity, 1.0F);
	}
	
	public static float getInteractionBoxWidthScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.INTERACTION_BOX_WIDTH, tickDelta);
	}
	
	public static float getInteractionBoxHeightScale(Entity entity)
	{
		return getInteractionBoxHeightScale(entity, 1.0F);
	}
	
	public static float getInteractionBoxHeightScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.INTERACTION_BOX_HEIGHT, tickDelta);
	}
	
	public static float getFallingScale(Entity entity)
	{
		return getFallingScale(entity, 1.0F);
	}
	
	public static float getFallingScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.FALLING, tickDelta);
	}
	
	public static float getStepHeightScale(Entity entity)
	{
		return getStepHeightScale(entity, 1.0F);
	}
	
	public static float getStepHeightScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.STEP_HEIGHT, tickDelta);
	}
	
	public static float getViewBobbingScale(Entity entity)
	{
		return getViewBobbingScale(entity, 1.0F);
	}
	
	public static float getViewBobbingScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.VIEW_BOBBING, tickDelta);
	}
	
	public static float getVisibilityScale(Entity entity)
	{
		return getVisibilityScale(entity, 1.0F);
	}
	
	public static float getVisibilityScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.VISIBILITY, tickDelta);
	}
	
	public static float getJumpHeightScale(Entity entity)
	{
		return getJumpHeightScale(entity, 1.0F);
	}
	
	public static float getJumpHeightScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.JUMP_HEIGHT, tickDelta);
	}
	
	public static float getMotionScale(Entity entity)
	{
		return getMotionScale(entity, 1.0F);
	}
	
	public static float getMotionScale(Entity entity, float tickDelta)
	{
		return getConfigurableTypedScale(entity, ScaleTypes.MOTION, () -> Platform.INSTANCE.getScaledMotion(), tickDelta);
	}
	
	public static float getFlightScale(Entity entity)
	{
		return getFlightScale(entity, 1.0F);
	}
	
	public static float getFlightScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.FLIGHT, tickDelta);
	}

	public static float getWalkingSpeedScale(Entity entity)
	{
		return getWalkingSpeedScale(entity, 1.0F);
	}

	public static float getWalkingSpeedScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.WALKING_SPEED, tickDelta);
	}

	public static float getSwimmingSpeedScale(Entity entity)
	{
		return getSwimmingSpeedScale(entity, 1.0F);
	}

	public static float getSwimmingSpeedScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.SWIMMING_SPEED, tickDelta);
	}

	public static float getLavaSwimmingSpeedScale(Entity entity)
	{
		return getLavaSwimmingSpeedScale(entity, 1.0F);
	}

	public static float getLavaSwimmingSpeedScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.LAVA_SWIMMING_SPEED, tickDelta);
	}

	public static float getPickupRangeScale(Entity entity)
	{
		return getPickupRangeScale(entity, 1.0F);
	}

	public static float getPickupRangeScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.PICKUP_RANGE, tickDelta);
	}

	public static float getKnockbackResistanceScale(Entity entity)
	{
		return getKnockbackResistanceScale(entity, 1.0F);
	}

	public static float getKnockbackResistanceScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.KNOCKBACK_RESISTANCE, tickDelta);
	}

	public static float getHungerDrainScale(Entity entity)
	{
		return getHungerDrainScale(entity, 1.0F);
	}

	public static float getHungerDrainScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.HUNGER_DRAIN, tickDelta);
	}

	public static float getArmorScale(Entity entity)
	{
		return getArmorScale(entity, 1.0F);
	}

	public static float getArmorScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.ARMOR, tickDelta);
	}
	
	public static float getBlockReachScale(Entity entity)
	{
		return getBlockReachScale(entity, 1.0F);
	}
	
	public static float getBlockReachScale(Entity entity, float tickDelta)
	{
		return getConfigurableTypedScale(entity, ScaleTypes.BLOCK_REACH, () -> Platform.INSTANCE.getScaledReach(), tickDelta);
	}
	
	public static float getEntityReachScale(Entity entity)
	{
		return getEntityReachScale(entity, 1.0F);
	}
	
	public static float getEntityReachScale(Entity entity, float tickDelta)
	{
		return getConfigurableTypedScale(entity, ScaleTypes.ENTITY_REACH, () -> Platform.INSTANCE.getScaledReach(), tickDelta);
	}
	
	// 1.21.11 的 scaleAttackRange(AttackRange, float) 无 1.21.1 对应物：
	// 1.21.2 起攻击距离改由物品组件 AttackRange 决定，1.21.1 仍是
	// Player.entityInteractionRange()（Attributes.ENTITY_INTERACTION_RANGE）返回 double，
	// 由 PlayerEntityMixin 直接缩放，故此处不再提供该方法。

	public static float getMiningSpeedScale(Entity entity)
	{
		return getMiningSpeedScale(entity, 1.0F);
	}
	
	public static float getMiningSpeedScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.MINING_SPEED, tickDelta);
	}
	
	public static float getAttackSpeedScale(Entity entity)
	{
		return getAttackSpeedScale(entity, 1.0F);
	}
	
	public static float getAttackSpeedScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.ATTACK_SPEED, tickDelta);
	}
	
	public static float getKnockbackScale(Entity entity)
	{
		return getKnockbackScale(entity, 1.0F);
	}
	
	public static float getKnockbackScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.KNOCKBACK, tickDelta);
	}
	
	public static float getAttackScale(Entity entity)
	{
		return getAttackScale(entity, 1.0F);
	}
	
	public static float getAttackScale(Entity entity, float tickDelta)
	{
		return getConfigurableTypedScale(entity, ScaleTypes.ATTACK, () -> Platform.INSTANCE.getScaledAttack(), tickDelta);
	}
	
	public static float getDefenseScale(Entity entity)
	{
		return getDefenseScale(entity, 1.0F);
	}
	
	public static float getDefenseScale(Entity entity, float tickDelta)
	{
		return getConfigurableTypedScale(entity, ScaleTypes.DEFENSE, () -> Platform.INSTANCE.getScaledDefense(), tickDelta);
	}
	
	public static float getHealthScale(Entity entity)
	{
		return getHealthScale(entity, 1.0F);
	}
	
	public static float getHealthScale(Entity entity, float tickDelta)
	{
		return getConfigurableTypedScale(entity, ScaleTypes.HEALTH, () -> Platform.INSTANCE.getScaledHealth(), tickDelta);
	}
	
	public static float getDropScale(Entity entity)
	{
		return getDropScale(entity, 1.0F);
	}
	
	public static float getDropScale(Entity entity, float tickDelta)
	{
		return getConfigurableTypedScale(entity, ScaleTypes.DROPS, () -> Platform.INSTANCE.getScaledItemDrops(), tickDelta);
	}
	
	public static float getHeldItemScale(Entity entity)
	{
		return getHeldItemScale(entity, 1.0F);
	}
	
	public static float getHeldItemScale(Entity entity, float tickDelta)
	{
		return getConfigurableTypedScale(entity, ScaleTypes.HELD_ITEM, Boolean.TRUE::booleanValue, tickDelta);
	}
	
	public static float getProjectileScale(Entity entity)
	{
		return getProjectileScale(entity, 1.0F);
	}
	
	public static float getProjectileScale(Entity entity, float tickDelta)
	{
		return getConfigurableTypedScale(entity, ScaleTypes.PROJECTILES, () -> Platform.INSTANCE.getScaledProjectiles(), tickDelta);
	}
	
	public static float getExplosionScale(Entity entity)
	{
		return getExplosionScale(entity, 1.0F);
	}
	
	public static float getExplosionScale(Entity entity, float tickDelta)
	{
		return getConfigurableTypedScale(entity, ScaleTypes.EXPLOSIONS, () -> Platform.INSTANCE.getScaledExplosions(), tickDelta);
	}
	
	public static float getWaterVisibilityScale(Entity entity)
	{
		return getWaterVisibilityScale(entity, 1.0F);
	}

	public static float getWaterVisibilityScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.WATER_VISIBILITY, tickDelta);
	}

	public static float getLavaVisibilityScale(Entity entity)
	{
		return getLavaVisibilityScale(entity, 1.0F);
	}

	public static float getLavaVisibilityScale(Entity entity, float tickDelta)
	{
		return getTypedScale(entity, ScaleTypes.LAVA_VISIBILITY, tickDelta);
	}

	public static float getConfigurableTypedScale(Entity entity, ScaleType type, Supplier<Boolean> config, float tickDelta)
	{
		return config.get() ? getTypedScale(entity, type, tickDelta) : type.getDefaultBaseScale();
	}
	
	public static float getTypedScale(Entity entity, ScaleType type, float tickDelta)
	{
		return entity == null ? type.getDefaultBaseScale() : type.getScaleData(entity).getScale(tickDelta);
	}
}
