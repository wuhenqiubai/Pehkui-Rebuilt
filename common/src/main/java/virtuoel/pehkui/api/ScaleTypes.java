package virtuoel.pehkui.api;

import net.minecraft.resources.ResourceLocation;
import virtuoel.pehkui.Pehkui;

public class ScaleTypes
{
	public static final ScaleType INVALID = register(ScaleRegistries.getDefaultId(ScaleRegistries.SCALE_TYPES));
	public static final ScaleType BASE = registerBase();

	private static ScaleType registerBase()
	{
		final ScaleType base = registerDimensionScale("base", null, ScaleModifiers.BASE_MULTIPLIER, ScaleModifiers.BASE_DIVISOR);

		// 原版 scale 属性折入 BASE：BASE.getScale = Pehkui baseScale × 原版 scale
		base.getDefaultBaseValueModifiers().add(ScaleModifiers.VANILLA_SCALE);

		return base;
	}

	public static final ScaleType WIDTH = registerDimensionScale("width", ScaleModifiers.BASE_MULTIPLIER, ScaleModifiers.WIDTH_MULTIPLIER);
	public static final ScaleType HEIGHT = registerDimensionScale("height", ScaleModifiers.BASE_MULTIPLIER, ScaleModifiers.HEIGHT_MULTIPLIER);
	public static final ScaleType EYE_HEIGHT = registerDimensionScale("eye_height", ScaleModifiers.HEIGHT_MULTIPLIER);
	public static final ScaleType HITBOX_WIDTH = registerDimensionScale("hitbox_width", ScaleModifiers.WIDTH_MULTIPLIER);
	public static final ScaleType HITBOX_HEIGHT = registerDimensionScale("hitbox_height", ScaleModifiers.HEIGHT_MULTIPLIER);
	public static final ScaleType INTERACTION_BOX_WIDTH = register("interaction_box_width");
	public static final ScaleType INTERACTION_BOX_HEIGHT = register("interaction_box_height");
	public static final ScaleType MODEL_WIDTH = register("model_width", ScaleModifiers.WIDTH_MULTIPLIER);
	public static final ScaleType MODEL_HEIGHT = register("model_height", ScaleModifiers.HEIGHT_MULTIPLIER);
	public static final ScaleType THIRD_PERSON = register("third_person", ScaleModifiers.HEIGHT_MULTIPLIER);
	public static final ScaleType MOTION = register("motion", ScaleModifiers.BASE_MULTIPLIER, ScaleModifiers.MOTION_MULTIPLIER, ScaleModifiers.MOTION_DIVISOR, ScaleModifiers.VANILLA_SCALE_DIVISOR);
	public static final ScaleType FALLING = register("falling", ScaleModifiers.MOTION_DIVISOR);
	public static final ScaleType STEP_HEIGHT = register("step_height", ScaleModifiers.MOTION_MULTIPLIER);
	public static final ScaleType VIEW_BOBBING = register("view_bobbing", ScaleModifiers.MOTION_MULTIPLIER);
	public static final ScaleType VISIBILITY = register("visibility", ScaleModifiers.BASE_MULTIPLIER, ScaleModifiers.VANILLA_SCALE_DIVISOR);
	public static final ScaleType JUMP_HEIGHT = register("jump_height");
	public static final ScaleType FLIGHT = register("flight");
	public static final ScaleType REACH = register("reach", ScaleModifiers.BASE_MULTIPLIER, ScaleModifiers.VANILLA_SCALE_DIVISOR);
	public static final ScaleType BLOCK_REACH = register("block_reach", ScaleModifiers.REACH_MULTIPLIER);
	public static final ScaleType ENTITY_REACH = register("entity_reach", ScaleModifiers.REACH_MULTIPLIER);
	public static final ScaleType MINING_SPEED = register("mining_speed");
	public static final ScaleType ATTACK_SPEED = register("attack_speed");
	public static final ScaleType KNOCKBACK = register("knockback");
	public static final ScaleType ATTACK = register("attack");
	public static final ScaleType DEFENSE = register("defense");
	public static final ScaleType HEALTH = register("health");
	public static final ScaleType DROPS = register("drops", ScaleModifiers.BASE_MULTIPLIER, ScaleModifiers.VANILLA_SCALE_DIVISOR);
	public static final ScaleType HELD_ITEM = register("held_item");
	public static final ScaleType PROJECTILES = register("projectiles", ScaleModifiers.BASE_MULTIPLIER, ScaleModifiers.VANILLA_SCALE_DIVISOR);
	public static final ScaleType EXPLOSIONS = register("explosions", ScaleModifiers.BASE_MULTIPLIER, ScaleModifiers.VANILLA_SCALE_DIVISOR);
	public static final ScaleType WALKING_SPEED = register("walking_speed");
	public static final ScaleType SWIMMING_SPEED = register("swimming_speed");
	public static final ScaleType LAVA_SWIMMING_SPEED = register("lava_swimming_speed");
	public static final ScaleType PICKUP_RANGE = register("pickup_range");
	public static final ScaleType KNOCKBACK_RESISTANCE = register("knockback_resistance");
	public static final ScaleType HUNGER_DRAIN = register("hunger_drain");
	public static final ScaleType ARMOR = register("armor");
	public static final ScaleType WATER_VISIBILITY = register("water_visibility");
	public static final ScaleType LAVA_VISIBILITY = register("lava_visibility");
	public static final ScaleType SNEAKING_EYE_HEIGHT = registerDimensionScale("sneaking_eye_height", null);
	
	private static ScaleType register(ResourceLocation id, ScaleType.Builder builder)
	{
		return ScaleRegistries.register(
			ScaleRegistries.SCALE_TYPES,
			id,
			builder.build()
		);
	}
	
	private static ScaleType register(ResourceLocation id)
	{
		final ScaleType.Builder builder = ScaleType.Builder.create();
		
		return register(id, builder);
	}
	
	private static ScaleType register(String path)
	{
		return register(Pehkui.id(path));
	}
	
	private static ScaleType register(String path, ScaleModifier valueModifier, ScaleModifier... dependentModifiers)
	{
		final ScaleType.Builder builder = ScaleType.Builder.create();
		
		if (valueModifier != null)
		{
			builder.addBaseValueModifier(valueModifier);
		}
		
		for (ScaleModifier scaleModifier : dependentModifiers)
		{
			builder.addDependentModifier(scaleModifier);
		}
		
		return register(Pehkui.id(path), builder);
	}
	
	private static ScaleType registerDimensionScale(String path, ScaleModifier valueModifier, ScaleModifier... dependentModifiers)
	{
		final ScaleType.Builder builder = ScaleType.Builder.create()
			.affectsDimensions();
		
		if (valueModifier != null)
		{
			builder.addBaseValueModifier(valueModifier);
		}
		
		for (ScaleModifier scaleModifier : dependentModifiers)
		{
			builder.addDependentModifier(scaleModifier);
		}
		
		return register(Pehkui.id(path), builder);
	}
}
