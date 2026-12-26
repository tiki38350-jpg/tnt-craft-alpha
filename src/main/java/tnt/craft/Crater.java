package tnt.craft;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Gräbt den Nuke-Krater über mehrere Ticks, damit das Spiel nicht einfriert. */
public final class Crater {
	private static final int POSITIONS_PER_TICK = 25_000;
	private static final List<Crater> ACTIVE = new ArrayList<>();

	private final ServerLevel level;
	private final BlockPos center;
	private final int radius;
	private int x;
	private int y;
	private int z;

	private Crater(ServerLevel level, BlockPos center, int radius) {
		this.level = level;
		this.center = center;
		this.radius = radius;
		this.x = -radius;
		this.y = radius;
		this.z = -radius;
	}

	static void add(ServerLevel level, BlockPos center, int radius) {
		ACTIVE.add(new Crater(level, center, radius));
	}

	static void tickAll() {
		ACTIVE.removeIf(Crater::tick);
	}

	static void clear() {
		ACTIVE.clear();
	}

	/** Gibt true zurück, wenn der Krater fertig ist. */
	private boolean tick() {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < POSITIONS_PER_TICK; i++) {
			// Halbe Höhe, damit der Krater breiter als tief wird
			double distance = Math.sqrt(x * x + y * y * 4.0 + z * z);
			if (distance <= radius - level.getRandom().nextInt(3)) {
				pos.set(center.getX() + x, center.getY() + y, center.getZ() + z);
				destroy(pos);
			}
			if (++x > radius) {
				x = -radius;
				if (++z > radius) {
					z = -radius;
					if (--y < -radius) {
						return true;
					}
				}
			}
		}
		return false;
	}

	private void destroy(BlockPos pos) {
		if (level.isOutsideBuildHeight(pos) || !level.isLoaded(pos)) {
			return;
		}
		BlockState state = level.getBlockState(pos);
		// Bedrock und sehr harte Blöcke wie Obsidian bleiben stehen
		if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || state.getBlock().getExplosionResistance() >= 1000) {
			return;
		}
		if (state.getBlock() instanceof CustomTntBlock tnt) {
			tnt.prime(level, pos.immutable(), null, 20 + level.getRandom().nextInt(40));
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
	}
}
