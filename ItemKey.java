package com.rejamus.kitpreview;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * What makes two stacks "the same" for the kit check: item type, enchantments,
 * stored enchantments (books) and potion contents. Damage and count are ignored.
 */
public record ItemKey(Item item, ItemEnchantments enchantments, ItemEnchantments stored, PotionContents potion) {
	public static ItemKey of(ItemStack stack) {
		return new ItemKey(
			stack.getItem(),
			stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY),
			stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY),
			stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
		);
	}
}
