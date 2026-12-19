package net.arcane.tomes;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/**
 * Чара «Магнетизм» (на броне): притягивает выброшенные предметы к игроку,
 * который носит хотя бы один предмет с этой чарой.
 *
 * <p>Радиус: 4 + 2 × уровень блоков. Работает раз в 5 тиков на сервере.</p>
 */
public final class Magnet {
	private static final EquipmentSlot[] ARMOR_SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};

	private static int tickCounter = 0;

	private Magnet() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (++tickCounter % 5 != 0) {
				return;
			}

			for (ServerLevel level : server.getAllLevels()) {
				for (ServerPlayer player : level.players()) {
					pullItems(level, player);
				}
			}
		});
	}

	private static void pullItems(ServerLevel level, ServerPlayer player) {
		Optional<Holder<Enchantment>> magnet = ArcaneTomes.enchantment(level, ArcaneTomes.MAGNET);
		if (magnet.isEmpty()) {
			return;
		}

		int enchantLevel = 0;
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			ItemStack stack = player.getItemBySlot(slot);
			if (stack.isEmpty()) {
				continue;
			}
			enchantLevel = Math.max(enchantLevel, EnchantmentHelper.getItemEnchantmentLevel(magnet.get(), stack));
		}
		if (enchantLevel <= 0) {
			return;
		}

		double radius = 4.0 + 2.0 * enchantLevel;
		AABB box = player.getBoundingBox().inflate(radius);
		List<ItemEntity> items = level.getEntities(EntityTypeTest.forClass(ItemEntity.class), box, item -> true);
		if (items.isEmpty()) {
			return;
		}

		Vec3 target = player.position().add(0.0, 0.5, 0.0);
		for (ItemEntity item : items) {
			Vec3 delta = target.subtract(item.position());
			double distance = delta.length();
			if (distance > radius || distance < 1.2) {
				continue;
			}

			double speed = Math.min(0.5, 0.18 + 0.30 * (1.0 - distance / radius) + 0.04 * enchantLevel);
			item.setDeltaMovement(delta.normalize().scale(speed));

			if (distance < 2.0) {
				// Снимаем задержку подбора — предметы, выброшенные игроком, подбираются сразу.
				item.setNoPickUpDelay();
			}
		}
	}
}
