package virtuoel.pehkui.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import virtuoel.pehkui.util.Platform;

public final class ScaleRuleConditions
{
	public static boolean modsLoaded(final JsonObject json)
	{
		final JsonElement required = json.get("required_mods");

		if (required == null || !required.isJsonArray())
		{
			return true;
		}

		for (final JsonElement mod : required.getAsJsonArray())
		{
			if (!Platform.INSTANCE.isModLoaded(mod.getAsString()))
			{
				return false;
			}
		}

		return true;
	}

	private ScaleRuleConditions()
	{
	}
}
