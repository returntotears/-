package com.qwer.visuals.knife;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Каталог ножей и скинов + кэш "виртуальных" ItemStack.
 *
 * ВАЖНО (1.21.4+): модели предметов подключаются через items definition
 * (assets/qwervisuals/items/<id>.json), а не через прямую загрузку model JSON.
 * Поэтому на каждую пару нож+скин нужен свой id: knife_<model>_<skin>.
 * 24 дочерние модели (parent + подмена текстуры) и 24 items definition
 * создаёт KnifeResourceGenerator (запускается один раз из IDE).
 */
public final class KnifeModels {
    public static final String NS = "qwervisuals";
    public static final String ID_PREFIX = "knife_";

    public enum Model {
        BAYONET("Bayonet", "bayonet"),
        M9_BAYONET("M9 Bayonet", "m9_bayonet"),
        BUTTERFLY("Butterfly", "butterfly"),
        KARAMBIT("Karambit", "karambit");

        public final String display;
        public final String file;

        Model(String display, String file) {
            this.display = display;
            this.file = file;
        }

        public static Model byDisplay(String name) {
            for (Model m : values()) if (m.display.equalsIgnoreCase(name)) return m;
            return BAYONET;
        }
    }

    public enum Skin {
        AUTOTRONIC("Autotronic", "autotronic"),
        EMERALD("Emerald", "emerald"),
        SAPPHIRE("Sapphire", "sapphire"),
        AMETHYST("Amethyst", "amethyst"),
        OBSIDIAN("Obsidian", "obsidian"),
        SNOWFALL("Snowfall", "snowfall");

        public final String display;
        public final String file;

        Skin(String display, String file) {
            this.display = display;
            this.file = file;
        }

        public static Skin byDisplay(String name) {
            for (Skin s : values()) if (s.display.equalsIgnoreCase(name)) return s;
            return AUTOTRONIC;
        }
    }

    private static final Map<String, ItemStack> STACKS = new HashMap<>();
    private static final Set<Identifier> BAKED = ConcurrentHashMap.newKeySet();

    private KnifeModels() {}

    public static Identifier itemModelId(Model model, Skin skin) {
        return Identifier.of(NS, ID_PREFIX + model.file + "_" + skin.file);
    }

    public static String[] modelNames() {
        Model[] v = Model.values();
        String[] r = new String[v.length];
        for (int i = 0; i < v.length; i++) r[i] = v[i].display;
        return r;
    }

    public static String[] skinNames() {
        Skin[] v = Skin.values();
        String[] r = new String[v.length];
        for (int i = 0; i < v.length; i++) r[i] = v[i].display;
        return r;
    }

    /** Виртуальный предмет, чей item_model указывает на наш items definition. */
    public static ItemStack stackFor(Model model, Skin skin) {
        return STACKS.computeIfAbsent(model.file + "_" + skin.file, k -> {
            ItemStack stack = new ItemStack(Items.PAPER);
            stack.set(DataComponentTypes.ITEM_MODEL, itemModelId(model, skin));
            return stack;
        });
    }

    public static boolean isKnifeId(Identifier id) {
        return id != null && NS.equals(id.getNamespace()) && id.getPath().startsWith(ID_PREFIX);
    }

    public static boolean isKnifeStack(ItemStack stack) {
        return stack != null && !stack.isEmpty() && isKnifeId(stack.get(DataComponentTypes.ITEM_MODEL));
    }

    public static void markBaked(Identifier id) {
        BAKED.add(id);
    }

    public static void clearBaked() {
        BAKED.clear();
    }

    public static boolean isBaked(Identifier id) {
        return BAKED.contains(id);
    }
}
