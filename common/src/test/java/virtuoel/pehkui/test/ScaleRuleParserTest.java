package virtuoel.pehkui.test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import net.minecraft.SharedConstants;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import virtuoel.pehkui.data.ScaleRuleParser;

public final class ScaleRuleParserTest
{
	private static RegistryOps<JsonElement> ops;

	@BeforeAll
	public static void bootstrap() throws Exception
	{
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		ops = RegistryOps.create(JsonOps.INSTANCE, registryAccess());
	}

	@Test
	public void matchesUnprefixedEntityType()
	{
		final List<EntityType<?>> types = types("{\"entity_type\":\"minecraft:zombie\"}");
		assertNotNull(types);
		assertTrue(types.contains(EntityTypes.ZOMBIE));
	}

	@Test
	public void matchesPrefixedEntityType()
	{
		final List<EntityType<?>> types = types("{\"minecraft:entity_type\":\"minecraft:zombie\"}");
		assertNotNull(types);
		assertTrue(types.contains(EntityTypes.ZOMBIE));
	}

	@Test
	public void ignoresLegacyTypeKey()
	{
		assertNull(types("{\"type\":\"minecraft:zombie\"}"));
	}

	private static List<EntityType<?>> types(String conditions)
	{
		return ScaleRuleParser.parseEntityTypes(ops, JsonParser.parseString(conditions));
	}

	private static RegistryAccess registryAccess() throws Exception
	{
		final Method method = RegistryAccess.class.getDeclaredMethod("fromRegistryOfRegistries", Registry.class);
		method.setAccessible(true);
		return (RegistryAccess) method.invoke(null, BuiltInRegistries.REGISTRY);
	}
}
