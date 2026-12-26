package com.denfop.register;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class RegisterOreDictionary {
    public static final List<String> list_baseore1 = itemNames7();
    public static final List<String> list_mineral = itemNames8();
    public static final List<String> list_string = itemNames();
    public static final List<String> list_string1 = itemNames1();
    public static final List<String> list_heavyore = itemNames2();
    public static final List<String> list_baseore = itemNames6();
    public static final List<String> spaceElementList = Arrays.asList("Adamantium", "Bloodstone",
            "Draconid", "Meteoric", "Mithril", "Orichalcum"
    );
    public static final List<String> standardList = Arrays.asList("Copper", "Tin", "Lead", "Iron", "Gold",
            "Osmium", "Tantalum",
            "Cadmium"
    );

    public static List<String> itemNames7() {
        return Arrays.asList(
                "Arsenic",
                "Barium",
                "Bismuth",
                "Gadolinium",
                "Gallium",
                "Hafnium",
                "Yttrium",
                "Molybdenum",
                "Neodymium",
                "Niobium",
                "Palladium",
                "Polonium",
                "Strontium",
                "Thallium",
                "Zirconium"
        );
    }

    public static List<String> itemNames8() {
        return Arrays.asList(
                "ArsenoPyrite",
                "Braggite",
                "Wolframite",
                "Germanite",
                "Coltan",
                "Crocoite",
                "Xenotime",
                "Iridosmine",
                "Theophrastite",
                "Tetrahedrite",
                "Fergusonite",
                "Celestine",
                "Zircon",
                "Crystal"
        );
    }

    public static List<String> itemNames6() {
        List<String> list = new ArrayList<>();
        list.add("Mikhail");
        list.add("Aluminium");
        list.add("Vanadium");
        list.add("Tungsten");
        list.add("Cobalt");
        list.add("Magnesium");
        list.add("Nickel");
        list.add("Platinum");
        list.add("Titanium");
        list.add("Chromium");
        list.add("Spinel");
        list.add("Silver");
        list.add("Zinc");
        list.add("Manganese");
        list.add("Iridium");
        list.add("Germanium");
        return list;
    }

    public static List<String> itemNames2() {
        List<String> list = new ArrayList<>();
        list.add("Magnetite");
        list.add("Calaverite");
        list.add("Galena");
        list.add("Nickelite");
        list.add("Pyrite");
        list.add("Quartzite");
        list.add("Uranite");
        list.add("Azurite");
        list.add("Rhodonite");
        list.add("Alfildit");
        list.add("Euxenite");
        list.add("Smithsonite");
        list.add("Ilmenite");
        list.add("Todorokite");
        list.add("Ferroaugite");
        list.add("Scheelite");
        return list;
    }

    public static List<String> itemNames3() {
        List<String> list = new ArrayList<>();

        list.add("Americium");
        list.add("Neptunium");
        list.add("Curium");
        list.add("Ruby");
        list.add("Topaz");
        list.add("Sapphire");
        list.add("Thorium");

        return list;
    }

    public static List<String> itemNames1() {
        List<String> list = new ArrayList<>();
        list.add("Aluminumbronze");
        list.add("Alumel");
        list.add("Redbrass");
        list.add("Muntsa");
        list.add("Nichrome");
        list.add("Alcled");
        list.add("Vanadoalumite");
        list.add("Vitalium");
        list.add("Duralumin");
        list.add("Ferromanganese");
        list.add("AluminiumSilicon");
        list.add("BerylliumBronze");
        list.add("Zeliber");
        list.add("StainlessSteel");
        list.add("Inconel");
        list.add("Nitenol");
        list.add("Stellite");
        list.add("HafniumBoride");
        list.add("Woods");
        list.add("Nimonic");
        list.add("TantalumTungstenHafnium");
        list.add("Permalloy");
        list.add("AluminiumLithium");
        list.add("CobaltChrome");
        list.add("HafniumCarbide");
        list.add("MolybdenumSteel");
        list.add("NiobiumTitanium");
        list.add("Osmiridium");
        list.add("SuperalloyHaynes");
        list.add("SuperalloyRene");
        list.add("YttriumAluminiumGarnet");
        list.add("GalliumArsenic");
        return list;
    }

    public static List<String> itemNames4() {
        List<String> list = new ArrayList<>();
        list.add("Mikhail");
        list.add("Aluminium");
        list.add("Vanadium");
        list.add("Tungsten");
        list.add("Cobalt");
        list.add("Magnesium");
        list.add("Nickel");
        list.add("Platinum");
        list.add("Titanium");
        list.add("Chromium");
        list.add("Spinel");
        list.add("Silver");
        list.add("Zinc");
        list.add("Manganese");
        list.add("Iridium");
        list.add("Germanium");
        return list;
    }

    public static List<String> itemNames() {
        List<String> list = new ArrayList<>();
        list.add("Mikhail");
        list.add("Aluminium");
        list.add("Vanadium");
        list.add("Tungsten");
        list.add("Invar");
        list.add("Caravky");
        list.add("Cobalt");
        list.add("Magnesium");
        list.add("Nickel");
        list.add("Platinum");
        list.add("Titanium");
        list.add("Chromium");
        list.add("Spinel");
        list.add("Electrum");
        list.add("Silver");
        list.add("Zinc");
        list.add("Manganese");
        list.add("Iridium");
        list.add("Germanium");
        return list;
    }
}
