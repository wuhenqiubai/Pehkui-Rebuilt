package virtuoel.pehkui.mixin.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import virtuoel.pehkui.util.PehkuiBlockStateExtensions;
import virtuoel.pehkui.util.Platform;


@Mixin(NetherPortalBlock.class)
public abstract class PortalBlockMixin
{
	@Inject(at = @At("HEAD"), method = "entityInside", cancellable = true)
	private void pehkui$onEntityCollision(BlockState state, Level world, BlockPos pos, Entity entity, InsideBlockEffectApplier handler, boolean tick, CallbackInfo info)
	{
		if (Platform.INSTANCE.getAccurateNetherPortals())
		{
			if (!entity.getBoundingBox().intersects(((PehkuiBlockStateExtensions) state).pehkui_getOutlineShape(world, pos).bounds().move(pos)))
			{
				info.cancel();
			}
		}
	}
}
