package tnt.craft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.PrimedTnt;

import java.util.function.BiConsumer;

/** Alle TNT-Sorten: Name, Lunte in Ticks (20 = 1 Sekunde) und Effekt. */
public enum TntType {
	TNT_X10("tnt_x10", 80, (level, tnt) -> Effects.cluster(level, tnt, 10)),
	TNT_X100("tnt_x100", 100, (level, tnt) -> Effects.cluster(level, tnt, 100)),
	CREEPER("creeper_tnt", 80, Effects::creeper),
	ENDER("ender_tnt", 80, Effects::ender),
	NUKE("nuke_tnt", 200, Effects::nuke),
	ICE("ice_tnt", 80, Effects::ice),
	FIRE("fire_tnt", 80, Effects::fire),
	X("x_tnt", 80, Effects::cross);

	public final String id;
	public final int fuse;
	public final BiConsumer<ServerLevel, PrimedTnt> effect;

	TntType(String id, int fuse, BiConsumer<ServerLevel, PrimedTnt> effect) {
		this.id = id;
		this.fuse = fuse;
		this.effect = effect;
	}
}
