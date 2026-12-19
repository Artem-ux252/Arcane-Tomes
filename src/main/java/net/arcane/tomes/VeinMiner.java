package net.arcane.tomes;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

/**
 * Чара «Жилорез»: при добыче блока дополнительно ломает смежные блоки того же вида
 * (до 16 × уровень блоков за одно касание).
 *
 * <p>Лишние блоки ломаются программно ({@code Level#destroyBlock}), а их дропы считаются
 * через {@code Block#dropResources} — то есть проходят через обычные лут-таблицы и событие
 * {@code MODIFY_DROPS}, поэтому «Автоплавка» и «Удача» сочетаются с «Жилорезом».</p>
 */
public final class VeinMiner {
	private static final int BLOCKS_PER_LEVEL = 16;

	private VeinMiner() {
	}

	public static void register() {
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (state.isAir()) {
				return;
			}

			ItemStack tool = player.getMainHandItem();
			Optional<Holder<Enchantment>> veinMiner = ArcaneTomes.enchantment(level, ArcaneTomes.VEIN_MINER);
			if (veinMiner.isEmpty()) {
				return;
			}
			int enchantLevel = EnchantmentHelper.getItemEnchantmentLevel(veinMiner.get(), tool);
			if (enchantLevel <= 0) {
				return;
			}

			Block startBlock = state.getBlock();
			int maxBlocks = BLOCKS_PER_LEVEL * enchantLevel;

			ArrayDeque<BlockPos> queue = new ArrayDeque<>();
			Set<BlockPos> visited = new HashSet<>();
			queue.add(pos);
			visited.add(pos);

			int broken = 0;
			while (!queue.isEmpty() && broken < maxBlocks) {
				BlockPos current = queue.poll();
				for (Direction direction : Direction.values()) {
					BlockPos next = current.relative(direction);
					if (!visited.add(next)) {
						continue;
					}

					BlockState candidate = level.getBlockState(next);
					if (candidate.getBlock() != startBlock || candidate.isAir()) {
						continue;
					}
					// Блоки с блок-сущностями (сундуки, печи...) не трогаем.
					if (candidate.hasBlockEntity()) {
						continue;
					}
					// Неразрушаемые блоки (бедрок и т.п.).
					if (candidate.getDestroySpeed(level, next) < 0.0F) {
						continue;
					}
					// Инструмент должен уметь добыть блок (если для него нужен правильный инструмент).
					if (candidate.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(candidate)) {
						continue;
					}

					// Считаем дропы как при обычной добыче (с учётом Удачи/Шёлкового касания/Автоплавки),
					// затем убираем блок без стандартного дропа.
					Block.dropResources(candidate, level, next, level.getBlockEntity(next), player, tool);
					level.destroyBlock(next, false, player, 3);

					broken++;
					if (broken >= maxBlocks) {
						break;
					}
					queue.add(next);
				}
			}

			// Чары стоят на инструменте — durability за каждый дополнительно сломанный блок.
			if (broken > 0 && !player.getAbilities().instabuild) {
				tool.hurtAndBreak(broken, player, EquipmentSlot.MAINHAND);
			}
		});
	}
}
