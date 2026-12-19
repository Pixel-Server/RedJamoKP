package com.rejamus.kitpreview;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Compares the player's inventory with a kit. */
public final class KitMatcher {
	private KitMatcher() {
	}

	/**
	 * @param present       inventory slots that hold something the kit needs (green)
	 * @param missingBySlot kit target slot -> what is still missing there (red)
	 * @param totals        everything still missing, merged by item (for the list)
	 */
	public record Result(Set<Integer> present, Map<Integer, ItemStack> missingBySlot, List<ItemStack> totals) {
	}

	public static Result compute(Kit kit, Inventory inv, RegistryAccess access, ItemStack carried) {
		Map<Integer, ItemStack> wanted = kit.stacks(access);
		int size = Math.min(KitStore.SLOT_COUNT, inv.getContainerSize());
		int[] claimed = new int[KitStore.SLOT_COUNT];
		int carriedFree = carried == null || carried.isEmpty() ? 0 : carried.getCount();
		ItemKey carriedKey = carriedFree > 0 ? ItemKey.of(carried) : null;

		Map<Integer, Integer> remaining = new TreeMap<>();

		// Phase 1: the item sits in exactly the slot the kit wants.
		for (Map.Entry<Integer, ItemStack> e : wanted.entrySet()) {
			int slot = e.getKey();
			ItemStack want = e.getValue();
			int need = want.getCount();
			if (slot >= 0 && slot < size) {
				ItemStack have = inv.getItem(slot);
				if (!have.isEmpty() && ItemKey.of(have).equals(ItemKey.of(want))) {
					int take = Math.min(need, have.getCount() - claimed[slot]);
					claimed[slot] += take;
					need -= take;
				}
			}
			remaining.put(slot, need);
		}

		// Phase 2: the item is somewhere else in the inventory (or on the mouse cursor).
		for (Map.Entry<Integer, ItemStack> e : wanted.entrySet()) {
			int slot = e.getKey();
			int need = remaining.get(slot);
			if (need <= 0) {
				continue;
			}
			ItemKey key = ItemKey.of(e.getValue());
			for (int i = 0; i < size && need > 0; i++) {
				ItemStack have = inv.getItem(i);
				if (have.isEmpty() || !ItemKey.of(have).equals(key)) {
					continue;
				}
				int free = have.getCount() - claimed[i];
				if (free <= 0) {
					continue;
				}
				int take = Math.min(free, need);
				claimed[i] += take;
				need -= take;
			}
			if (need > 0 && carriedKey != null && carriedFree > 0 && carriedKey.equals(key)) {
				int take = Math.min(carriedFree, need);
				carriedFree -= take;
				need -= take;
			}
			remaining.put(slot, need);
		}

		Set<Integer> present = new HashSet<>();
		for (int i = 0; i < size; i++) {
			if (claimed[i] > 0) {
				present.add(i);
			}
		}

		Map<Integer, ItemStack> missingBySlot = new TreeMap<>();
		Map<ItemKey, ItemStack> totals = new LinkedHashMap<>();
		for (Map.Entry<Integer, ItemStack> e : wanted.entrySet()) {
			int need = remaining.get(e.getKey());
			if (need <= 0) {
				continue;
			}
			ItemStack missing = e.getValue().copy();
			missing.setCount(need);
			if (missing.isDamageableItem()) {
				missing.setDamageValue(0);
			}
			missingBySlot.put(e.getKey(), missing);

			ItemKey key = ItemKey.of(missing);
			ItemStack total = totals.get(key);
			if (total == null) {
				totals.put(key, missing.copy());
			} else {
				total.setCount(total.getCount() + need);
			}
		}

		return new Result(present, missingBySlot, new ArrayList<>(totals.values()));
	}
}
