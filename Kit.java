package com.rejamus.kitpreview;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.TreeMap;

/**
 * A saved kit: a name plus the stacks of every inventory slot
 * (0-8 hotbar, 9-35 inventory, 36-39 armor feet..head, 40 offhand).
 * Stacks are stored as JSON so enchantments and other components survive.
 */
public final class Kit {
	public final String name;
	public final Map<Integer, JsonElement> raw = new TreeMap<>();

	private Map<Integer, ItemStack> cache;
	private RegistryAccess cacheFor;

	public Kit(String name) {
		this.name = name;
	}

	public void invalidate() {
		this.cache = null;
		this.cacheFor = null;
	}

	/** Decoded stacks (must not be modified by callers). */
	public Map<Integer, ItemStack> stacks(RegistryAccess access) {
		if (this.cache == null || this.cacheFor != access) {
			RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, access);
			Map<Integer, ItemStack> decoded = new TreeMap<>();
			for (Map.Entry<Integer, JsonElement> e : this.raw.entrySet()) {
				ItemStack.CODEC.parse(ops, e.getValue()).result().ifPresent(stack -> decoded.put(e.getKey(), stack));
			}
			this.cache = decoded;
			this.cacheFor = access;
		}
		return this.cache;
	}
}
