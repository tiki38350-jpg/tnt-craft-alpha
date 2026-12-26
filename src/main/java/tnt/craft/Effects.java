package tnt.craft;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class Effects {
	private Effects() {
	}

	private static void explode(ServerLevel level, PrimedTnt tnt, double x, double y, double z, float power, boolean fire) {
		level.explode(tnt, x, y, z, power, fire, Level.ExplosionInteraction.TNT);
	}

	/** Verteilt viele normale TNTs in alle Richtungen. */
	static void cluster(ServerLevel level, PrimedTnt tnt, int amount) {
		RandomSource random = level.getRandom();
		for (int i = 0; i < amount; i++) {
			PrimedTnt child = new PrimedTnt(level, tnt.getX(), tnt.getY() + 0.5, tnt.getZ(), tnt.getOwner());
			child.setDeltaMovement((random.nextDouble() - 0.5) * 1.4, 0.3 + random.nextDouble() * 0.7,
					(random.nextDouble() - 0.5) * 1.4);
			child.setFuse(40 + random.nextInt(40));
			level.addFreshEntity(child);
		}
	}

	static void creeper(ServerLevel level, PrimedTnt tnt) {
		explode(level, tnt, tnt.getX(), tnt.getY(), tnt.getZ(), 5.0F, false);
		for (int i = 0; i < 6; i++) {
			BlockPos pos = tnt.blockPosition().offset(level.getRandom().nextInt(7) - 3, 1,
					level.getRandom().nextInt(7) - 3);
			EntityType.CREEPER.spawn(level, pos, EntitySpawnReason.TRIGGERED);
		}
	}

	/** Teleportiert alle Lebewesen weg und lässt eine Kugel aus Blöcken verschwinden. */
	static void ender(ServerLevel level, PrimedTnt tnt) {
		RandomSource random = level.getRandom();
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(tnt.blockPosition()).inflate(12))) {
			entity.randomTeleport(entity.getX() + (random.nextDouble() - 0.5) * 40, entity.getY() + random.nextInt(12),
					entity.getZ() + (random.nextDouble() - 0.5) * 40, true);
		}
		int radius = 7;
		BlockPos center = tnt.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
			BlockState state = level.getBlockState(pos);
			if (pos.distSqr(center) <= radius * radius && !state.isAir() && state.getDestroySpeed(level, pos) >= 0) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
			}
		}
		level.sendParticles(ParticleTypes.PORTAL, tnt.getX(), tnt.getY(), tnt.getZ(), 600, 4, 4, 4, 1.0);
	}

	static void nuke(ServerLevel level, PrimedTnt tnt) {
		BlockPos center = tnt.blockPosition();
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, tnt.getX(), tnt.getY() + 4, tnt.getZ(), 40, 10, 8, 10, 0);
		explode(level, tnt, tnt.getX(), tnt.getY(), tnt.getZ(), 12.0F, true);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(48))) {
			double distance = Math.sqrt(entity.distanceToSqr(tnt));
			if (distance < 48) {
				entity.hurtServer(level, level.damageSources().explosion(tnt, tnt.getOwner()),
						(float) (60 * (1 - distance / 48)));
				entity.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
			}
		}
		Crater.add(level, center, 32);
	}

	static void ice(ServerLevel level, PrimedTnt tnt) {
		int radius = 12;
		BlockPos center = tnt.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
			if (pos.distSqr(center) > radius * radius) {
				continue;
			}
			BlockState state = level.getBlockState(pos);
			if (state.is(Blocks.WATER)) {
				level.setBlock(pos, Blocks.PACKED_ICE.defaultBlockState(), 3);
			} else if (state.is(Blocks.LAVA)) {
				level.setBlock(pos, Blocks.OBSIDIAN.defaultBlockState(), 3);
			} else if (state.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(level, pos)) {
				level.setBlock(pos, Blocks.SNOW.defaultBlockState(), 3);
			}
		}
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(radius))) {
			entity.setTicksFrozen(entity.getTicksRequiredToFreeze() + 300);
			entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 3));
		}
		level.sendParticles(ParticleTypes.SNOWFLAKE, tnt.getX(), tnt.getY() + 1, tnt.getZ(), 800, 6, 3, 6, 0.1);
	}

	static void fire(ServerLevel level, PrimedTnt tnt) {
		BlockPos center = tnt.blockPosition();
		explode(level, tnt, tnt.getX(), tnt.getY(), tnt.getZ(), 5.0F, true);
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-10, -5, -10), center.offset(10, 5, 10))) {
			if (level.getRandom().nextInt(3) == 0 && level.getBlockState(pos).isAir()
					&& level.getBlockState(pos.below()).isSolidRender()) {
				level.setBlock(pos, BaseFireBlock.getState(level, pos), 3);
			}
		}
		level.sendParticles(ParticleTypes.FLAME, tnt.getX(), tnt.getY() + 1, tnt.getZ(), 600, 3, 2, 3, 0.3);
	}

	/** Explosionen in Form eines X. */
	static void cross(ServerLevel level, PrimedTnt tnt) {
		double x = tnt.getX();
		double y = tnt.getY();
		double z = tnt.getZ();
		explode(level, tnt, x, y, z, 5.0F, false);
		for (int i = 1; i <= 7; i++) {
			int d = i * 3;
			explode(level, tnt, x + d, y, z + d, 4.0F, false);
			explode(level, tnt, x - d, y, z - d, 4.0F, false);
			explode(level, tnt, x + d, y, z - d, 4.0F, false);
			explode(level, tnt, x - d, y, z + d, 4.0F, false);
		}
	}
}
