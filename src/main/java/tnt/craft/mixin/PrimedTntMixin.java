package tnt.craft.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tnt.craft.CustomTntBlock;

@Mixin(PrimedTnt.class)
public class PrimedTntMixin {
	@Inject(method = "explode", at = @At("HEAD"), cancellable = true)
	private void tntcraft$customExplosion(CallbackInfo info) {
		PrimedTnt tnt = (PrimedTnt) (Object) this;
		if (tnt.getBlockState().getBlock() instanceof CustomTntBlock block) {
			if (tnt.level() instanceof ServerLevel level && level.getGameRules().get(GameRules.TNT_EXPLODES)) {
				block.type.effect.accept(level, tnt);
			}
			info.cancel();
		}
	}
}
