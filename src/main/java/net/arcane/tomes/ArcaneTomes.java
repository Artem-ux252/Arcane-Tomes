package net.arcane.tomes;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

import net.fabricmc.api.ModInitializer;

/**
 * Arcane Tomes — новые чары, получаемые в виде зачарованных книг.
 *
 * <p>Чары регистрируются через data-файлы ({@code data/arcane_tomes/enchantment/*.json}),
 * а особая логика (плавка дропа, добыча жилы, магнетизм, лут с книгами) — кодом на Fabric API.</p>
 */
public final class ArcaneTomes implements ModInitializer {
	public static final String MOD_ID = "arcane_tomes";

	public static final Identifier SMELTING = id("smelting");
	public static final Identifier VEIN_MINER = id("vein_miner");
	public static final Identifier MAGNET = id("magnet");
	public static final Identifier LEECH = id("leech");
	public static final Identifier SPRING = id("spring");
	public static final Identifier QUICKBLADE = id("quickblade");

	/** Все чары мода в виде ключей реестра (для лут-таблиц и т.п.). */
	public static final List<ResourceKey<Enchantment>> ALL_ENCHANTMENTS = List.of(
			key(SMELTING),
			key(VEIN_MINER),
			key(MAGNET),
			key(LEECH),
			key(SPRING),
			key(QUICKBLADE));

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static ResourceKey<Enchantment> key(Identifier id) {
		return ResourceKey.create(Registries.ENCHANTMENT, id);
	}

	/** Находит зарегистрированную чару по идентификатору (после загрузки датапаков). */
	public static Optional<Holder<Enchantment>> enchantment(Level level, Identifier id) {
		return level.registryAccess()
				.lookupOrThrow(Registries.ENCHANTMENT)
				.get(id)
				.map(holder -> (Holder<Enchantment>) holder);
	}

	@Override
	public void onInitialize() {
		SmeltingDrops.register();
		VeinMiner.register();
		Magnet.register();
		BookLoot.register();
	}
}
