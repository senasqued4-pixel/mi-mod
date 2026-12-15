package com.acechador;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

public class Config {
    public enum Consequence { KILL, DAMAGE, EFFECTS }

    public static int minCooldown = 180, maxCooldown = 480, damage = 12;
    public static double spawnChance = 0.6, windowChance = 0.7, sleepChance = 0.3, ambushChance = 0.2;
    public static Consequence consequence = Consequence.KILL;

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("acechador.properties");
        try {
            if (!Files.exists(file)) {
                Files.writeString(file, """
                        # Esperas en segundos, probabilidades de 0.0 a 1.0
                        minCooldown=180
                        maxCooldown=480
                        spawnChance=0.6
                        windowChance=0.7
                        sleepChance=0.3
                        ambushChance=0.2
                        # KILL, DAMAGE o EFFECTS
                        consequence=KILL
                        damage=12
                        """);
            }
            Properties p = new Properties();
            try (var reader = Files.newBufferedReader(file)) { p.load(reader); }
            minCooldown = (int) num(p, "minCooldown", minCooldown);
            maxCooldown = (int) num(p, "maxCooldown", maxCooldown);
            damage = (int) num(p, "damage", damage);
            spawnChance = num(p, "spawnChance", spawnChance);
            windowChance = num(p, "windowChance", windowChance);
            sleepChance = num(p, "sleepChance", sleepChance);
            ambushChance = num(p, "ambushChance", ambushChance);
            consequence = Consequence.valueOf(p.getProperty("consequence", "KILL").trim().toUpperCase(Locale.ROOT));
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("[acechador] Configuración no válida: " + e.getMessage());
        }
    }

    private static double num(Properties p, String key, double fallback) {
        return Double.parseDouble(p.getProperty(key, String.valueOf(fallback)).trim());
    }
}
