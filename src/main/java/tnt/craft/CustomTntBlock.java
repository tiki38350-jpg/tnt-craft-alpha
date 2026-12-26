package tnt.craft;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Ein TNT-Block, der sich wie normales TNT zünden lässt. */
public class CustomTntBlock extends Block {
	public final TntType type;

	public CustomTntBlock(TntType type, Properties properties) {
		super(properties);
		this.type = type;
	}

	/** Erzeugt das gezündete TNT. Gibt false zurück, wenn TNT per Gamerule aus ist. */
	public boolean prime(Level level, BlockPos pos, @Nullable LivingEntity igniter, int fuse) {
		if (!(level instanceof ServerLevel server) || !server.getGameRules().get(GameRules.TNT_EXPLODES)) {
			return false;
		}
		PrimedTnt tnt = new PrimedTnt(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, igniter);
		tnt.setBlockState(defaultBlockState());
		tnt.setFuse(fuse);
		level.addFreshEntity(tnt);
		level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
		return true;
	}

	private void checkIgnition(Level level, BlockPos pos) {
		boolean fire = false;
		for (Direction direction : Direction.values()) {
			if (level.getBlockState(pos.relative(direction)).getBlock() instanceof BaseFireBlock) {
				fire = true;
			}
		}
		if ((fire || level.hasNeighborSignal(pos)) && prime(level, pos, null, type.fuse)) {
			level.removeBlock(pos, false);
		}
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(state.getBlock())) {
			checkIgnition(level, pos);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
			@Nullable Orientation orientation, boolean movedByPiston) {
		checkIgnition(level, pos);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
			Player player, InteractionHand hand, BlockHitResult hit) {
		boolean lighter = stack.is(Items.FLINT_AND_STEEL);
		if (!lighter && !stack.is(Items.FIRE_CHARGE)) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}
		if (prime(level, pos, player, type.fuse)) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
			if (lighter) {
				stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
			} else {
				stack.consume(1, player);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void wasExploded(ServerLevel level, BlockPos pos, Explosion explosion) {
		// Kettenreaktion mit kurzer Lunte
		prime(level, pos, explosion.getIndirectSourceEntity(), 10 + level.getRandom().nextInt(20));
	}

	@Override
	public boolean dropFromExplosion(Explosion explosion) {
		return false;
	}

	@Override
	protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
		BlockPos pos = hit.getBlockPos();
		if (projectile.isOnFire()) {
			LivingEntity owner = projectile.getOwner() instanceof LivingEntity living ? living : null;
			if (prime(level, pos, owner, type.fuse)) {
				level.removeBlock(pos, false);
			}
		}
	}
}
