package net.arcane.tomes;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;

/**
 * Добавляет зачарованные книги с чарами мода в сундуки подземелий:
 * <ul>
 *   <li>{@code minecraft:chests/simple_dungeon} — 12%,</li>
 *   <li>{@code minecraft:chests/stronghold_library} — 30%,</li>
 *   <li>{@code minecraft:chests/abandoned_mineshaft} — 6%.</li>
 * </ul>
 *
 * <p>Какая именно чара выпадет — выбирается случайно из всех чар мода.</p>
 */
public final class BookLoot {
	private static final ResourceKey<LootTable> DUNGEON =
			table("chests/simple_dungeon");
	private static final ResourceKey<LootTable> STRONGHOLD_LIBRARY =
			table("chests/stronghold_library");
	private static final ResourceKey<LootTable> ABANDONED_MINESHAFT =
			table("chests/abandoned_mineshaft");

	private BookLoot() {
	}

	private static ResourceKey<LootTable> table(String path) {
		return ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("minecraft", path));
	}

	public static void register() {
		LootTableEvents.MODIFY.register((key, tableBuilder, source, provider) -> {
			float chance;
			if (key.equals(DUNGEON)) {
				chance = 0.12F;
			} else if (key.equals(STRONGHOLD_LIBRARY)) {
				chance = 0.30F;
			} else if (key.equals(ABANDONED_MINESHAFT)) {
				chance = 0.06F;
			} else {
				return;
			}

			List<Holder<Enchantment>> holders = new ArrayList<>(ArcaneTomes.ALL_ENCHANTMENTS.size());
			var enchantments = provider.lookup(Registries.ENCHANTMENT);
			for (ResourceKey<Enchantment> enchantmentKey : ArcaneTomes.ALL_ENCHANTMENTS) {
				enchantments.flatMap(registry -> registry.get(enchantmentKey)).ifPresent(holders::add);
			}
			if (holders.size() != ArcaneTomes.ALL_ENCHANTMENTS.size()) {
				return;
			}

			tableBuilder.pool(LootPool.lootPool()
					.setRolls(ConstantValue.exactly(1.0F))
					.add(LootItem.lootTableItem(Items.ENCHANTED_BOOK)
							.setWeight(10)
							.apply(EnchantRandomlyFunction.randomEnchantment()
									.withOneOf(HolderSet.direct(holders))
									.allowingIncompatibleEnchantments()))
					.when(LootItemRandomChanceCondition.randomChance(chance))
					.build());
		});
	}
}
