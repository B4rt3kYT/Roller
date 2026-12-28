package pl.roller;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RollerMod implements ClientModInitializer {
    private static final String BUTTON_NAME = "Przebonuj przedmiot";
    private static final Pattern BONUS = Pattern.compile("Dodatkowe obra[żz]enia:?\\s*\\+?(-?\\d+)\\s*%");
    private static final int TIMEOUT = 60; // 3 s bez odpowiedzi = stop

    private KeyBinding guiKey, toggleKey;
    private Screen rolling;      // okno, w którym rolujemy (null = wyłączone)
    private ItemStack clicked;   // stan przycisku w chwili kliknięcia
    private int waited, settled, clicks;

    @Override
    public void onInitializeClient() {
        Config.load();
        guiKey = register("key.roller.gui", GLFW.GLFW_KEY_H);
        toggleKey = register("key.roller.toggle", GLFW.GLFW_KEY_P);

        // w otwartym ekwipunku zwykłe keybindy nie działają, więc P łapiemy na ekranie
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof HandledScreen<?>) {
                ScreenKeyboardEvents.afterKeyPress(screen).register((s, key, scancode, mods) -> {
                    if (toggleKey.matchesKey(key, scancode)) toggle(client, s);
                });
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (guiKey.wasPressed()) client.setScreen(new ConfigScreen());
            while (toggleKey.wasPressed()) { /* poza oknem eventu nic nie robi */ }
            tick(client);
        });
    }

    private static KeyBinding register(String id, int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(id, InputUtil.Type.KEYSYM, key, "category.roller"));
    }

    private void toggle(MinecraftClient client, Screen screen) {
        if (rolling != null) {
            stop(client, "Zatrzymano");
            return;
        }
        if (findButton(((HandledScreen<?>) screen).getScreenHandler()) == null) return;
        rolling = screen;
        clicked = null;
        waited = settled = clicks = 0;
        say(client, "Start: szukam " + Config.min + "-" + Config.max + "%");
    }

    private void tick(MinecraftClient client) {
        if (rolling == null) return;
        if (client.currentScreen != rolling || client.player == null) {
            stop(client, "Okno zamknięte, stop");
            return;
        }
        ScreenHandler handler = ((HandledScreen<?>) rolling).getScreenHandler();
        Slot button = findButton(handler);

        // czekamy, aż serwer przyśle nowy przycisk, a potem jeszcze "delay" ticków
        if (button == null || button.getStack() == clicked) {
            settled = 0;
            if (++waited > TIMEOUT) stop(client, "Brak odpowiedzi serwera, stop");
            return;
        }
        if (clicked != null && ++settled < Config.delay) return;

        Integer bonus = readBonus(button.getStack());
        if (bonus != null && bonus >= Config.min && (bonus <= Config.max || Config.stopAbove)) {
            client.player.playSound(net.minecraft.sound.SoundEvents.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            stop(client, "Trafione: " + bonus + "% po " + clicks + " kliknięciach");
            return;
        }
        // po pierwszym losowaniu brak odczytu oznacza, że coś się zmieniło: nie klikamy w ciemno
        if (bonus == null && clicks > 0) {
            stop(client, "Nie mogę odczytać procentu, stop");
            return;
        }
        if (clicks >= Config.maxClicks) {
            stop(client, "Limit kliknięć, stop");
            return;
        }
        clicked = button.getStack();
        waited = settled = 0;
        clicks++;
        client.interactionManager.clickSlot(handler.syncId, button.id, 0, SlotActionType.PICKUP, client.player);
    }

    private static Slot findButton(ScreenHandler handler) {
        for (Slot slot : handler.slots) {
            if (clean(slot.getStack().getName()).contains(BUTTON_NAME)) return slot;
        }
        return null;
    }

    private static Integer readBonus(ItemStack stack) {
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore == null) return null;
        for (Text line : lore.lines()) {
            Matcher m = BONUS.matcher(clean(line));
            if (m.find()) return Integer.parseInt(m.group(1));
        }
        return null;
    }

    private static String clean(Text text) {
        return Formatting.strip(text.getString());
    }

    private void stop(MinecraftClient client, String message) {
        rolling = null;
        clicked = null;
        say(client, message);
    }

    private static void say(MinecraftClient client, String message) {
        if (client.player != null) client.player.sendMessage(Text.literal("[Roller] " + message), false);
    }
}
