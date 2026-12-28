package pl.roller;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class Config {
    public static int min = 50, max = 58;
    public static int delay = 10;        // ticki po odpowiedzi serwera (20 = 1 s)
    public static int maxClicks = 200;   // bezpiecznik
    public static boolean stopAbove = true;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("roller.properties");

    public static void load() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(FILE)) {
            p.load(r);
            min = Integer.parseInt(p.getProperty("min", "50"));
            max = Integer.parseInt(p.getProperty("max", "58"));
            delay = Integer.parseInt(p.getProperty("delay", "10"));
            maxClicks = Integer.parseInt(p.getProperty("maxClicks", "200"));
            stopAbove = Boolean.parseBoolean(p.getProperty("stopAbove", "true"));
        } catch (IOException | NumberFormatException ignored) {
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("min", "" + min);
        p.setProperty("max", "" + max);
        p.setProperty("delay", "" + delay);
        p.setProperty("maxClicks", "" + maxClicks);
        p.setProperty("stopAbove", "" + stopAbove);
        try (Writer w = Files.newBufferedWriter(FILE)) {
            p.store(w, "Roller");
        } catch (IOException ignored) {
        }
    }
}
