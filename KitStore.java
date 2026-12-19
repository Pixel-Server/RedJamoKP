package com.rejamus.kitpreview;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Holds all kits and the active kit, and persists them to config/rejamus_kit_preview.json. */
public final class KitStore {
	private static final Logger LOGGER = LoggerFactory.getLogger("rejamus_kit_preview");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rejamus_kit_preview.json");

	/** Number of inventory slots we care about: 36 main + 4 armor + 1 offhand. */
	public static final int SLOT_COUNT = 41;

	public static final List<Kit> KITS = new ArrayList<>();
	public static String activeKit = null;

	private KitStore() {
	}

	public static Kit find(String name) {
		for (Kit kit : KITS) {
			if (kit.name.equalsIgnoreCase(name)) {
				return kit;
			}
		}
		return null;
	}

	public static Kit getActive() {
		return activeKit == null ? null : find(activeKit);
	}

	/**
	 * Saves the current inventory under the given name (replacing a kit of the same name).
	 *
	 * @return number of saved stacks
	 */
	public static int capture(String name, Inventory inventory, RegistryAccess access) {
		RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, access);
		Kit kit = new Kit(name);
		int size = Math.min(SLOT_COUNT, inventory.getContainerSize());
		for (int i = 0; i < size; i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.isEmpty()) {
				continue;
			}
			final int slot = i;
			ItemStack.CODEC.encodeStart(ops, stack).result().ifPresent(json -> kit.raw.put(slot, json));
		}
		if (kit.raw.isEmpty()) {
			return 0;
		}

		Kit existing = find(name);
		if (existing != null) {
			KITS.set(KITS.indexOf(existing), kit);
			if (activeKit != null && activeKit.equalsIgnoreCase(name)) {
				activeKit = name;
			}
		} else {
			KITS.add(kit);
		}
		save();
		return kit.raw.size();
	}

	public static void delete(Kit kit) {
		KITS.remove(kit);
		if (activeKit != null && activeKit.equalsIgnoreCase(kit.name)) {
			activeKit = null;
		}
		save();
	}

	public static void setActive(String name) {
		activeKit = name;
		save();
	}

	public static void load() {
		KITS.clear();
		activeKit = null;
		if (!Files.exists(FILE)) {
			return;
		}
		try (Reader reader = Files.newBufferedReader(FILE)) {
			JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
			if (root.has("active") && !root.get("active").isJsonNull()) {
				activeKit = root.get("active").getAsString();
			}
			if (root.has("kits")) {
				for (JsonElement element : root.getAsJsonArray("kits")) {
					JsonObject obj = element.getAsJsonObject();
					Kit kit = new Kit(obj.get("name").getAsString());
					for (Map.Entry<String, JsonElement> e : obj.getAsJsonObject("slots").entrySet()) {
						kit.raw.put(Integer.parseInt(e.getKey()), e.getValue());
					}
					KITS.add(kit);
				}
			}
		} catch (Exception e) {
			LOGGER.error("Could not read {}", FILE, e);
		}
	}

	public static void save() {
		JsonObject root = new JsonObject();
		if (activeKit != null) {
			root.addProperty("active", activeKit);
		}
		JsonArray kits = new JsonArray();
		for (Kit kit : KITS) {
			JsonObject obj = new JsonObject();
			obj.addProperty("name", kit.name);
			JsonObject slots = new JsonObject();
			for (Map.Entry<Integer, JsonElement> e : kit.raw.entrySet()) {
				slots.add(Integer.toString(e.getKey()), e.getValue());
			}
			obj.add("slots", slots);
			kits.add(obj);
		}
		root.add("kits", kits);
		try (Writer writer = Files.newBufferedWriter(FILE)) {
			GSON.toJson(root, writer);
		} catch (IOException e) {
			LOGGER.error("Could not write {}", FILE, e);
		}
	}
}
