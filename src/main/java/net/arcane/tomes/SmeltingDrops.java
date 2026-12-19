package net.arcane.tomes;

import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;

/**
 * Чара «Автоплавка»: плавит блочные дропы при добыче инструментом с этой чарой.
 *
 * <p>Работает через {@code LootTableEvents.MODIFY_DROPS}: событие срабатывает при генерации
 * лута блока (в контексте есть и TOOL, и BLOCK_STATE), поэтому Удача и Шёлковое касание
 * продолжают работать. Если на инструменте есть Шёлковое касание — плавка пропускается
 * (блок остаётся блоком).</p>
 *
 * <p>Мясные дропы мобов плавятся «бесплатно»: наша чара добавлена в ванильный тег
 * {@code #minecraft:smelts_loot}, который используют ванильные лут-таблицы мобов
 * (функция {@code minecraft:furnace_smelt}).</p>
 */
public final class SmeltingDrops {
	private static final RecipeManager.CachedCheck<SingleRecipeInput, ? extends AbstractCookingRecipe> SMELT_CHECK =
			RecipeManager.createCheck(RecipeType.SMELTING);

	private SmeltingDrops() {
	}

	public static void register() {
		LootTableEvents.MODIFY_DROPS.register((holder, context, drops) -> {
			if (drops.isEmpty()) {
				return;
			}
			// Добыча блока: в контексте есть и инструмент, и состояние блока.
			if (!context.hasParameter(LootContextParams.TOOL) || !context.hasParameter(LootContextParams.BLOCK_STATE)) {
				return;
			}

			ItemInstance tool = context.getOptionalParameter(LootContextParams.TOOL);
			if (tool == null) {
				return;
			}

			ServerLevel level = context.getLevel();
			Optional<Holder<Enchantment>> smelting = ArcaneTomes.enchantment(level, ArcaneTomes.SMELTING);
			if (smelting.isEmpty()) {
				return;
			}
			if (EnchantmentHelper.getItemEnchantmentLevel(smelting.get(), tool) <= 0) {
				return;
			}
			if (tool instanceof ItemStack stack && hasSilkTouch(stack)) {
				return;
			}

			for (int i = 0; i < drops.size(); i++) {
				final int index = i;
				ItemStack drop = drops.get(index);
				if (drop.isEmpty()) {
					continue;
				}
				SingleRecipeInput input = new SingleRecipeInput(drop);
				SMELT_CHECK.getRecipeFor(input, level)
						.map(RecipeHolder::value)
						.map(recipe -> recipe.assemble(input))
						.ifPresent(result -> {
							if (!result.isEmpty()) {
								drops.set(index, result);
							}
						});
			}
		});
	}

	private static boolean hasSilkTouch(ItemStack stack) {
		for (var entry : stack.getEnchantments().entrySet()) {
			if (entry.getKey().is(Enchantments.SILK_TOUCH)) {
				return true;
			}
		}
		return false;
	}
}
