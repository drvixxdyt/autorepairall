package pl.autorepair;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class AutoRepair implements ClientModInitializer {
    private static final double PROG = 0.5;          // 50% wytrzymalosci calego setu
    private static final long COOLDOWN_MS = 5_000;   // ponowna proba po 5 sekundach
    private static final double WOLNO = 0.1;         // bloki na tick (kucanie ok. 0.07, chod ok. 0.22)
    private static final int CHWILA_TICKI = 20;      // 20 tickow = 1 sekunda
    private static final EquipmentSlot[] SLOTY = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private static final Path PLIK = FabricLoader.getInstance().getConfigDir().resolve("autorepair.txt");

    static boolean wlaczony = true;
    private KeyBinding klawiszGui;
    private KeyBinding klawiszPrzelacz;
    private long ostatnio = 0;
    private int wolneTicki = 0;
    private double lastX;
    private double lastZ;

    @Override
    public void onInitializeClient() {
        wczytaj();
        klawiszGui = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autorepair.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.autorepair"));
        klawiszPrzelacz = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autorepair.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.autorepair"));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    static void przelacz() {
        wlaczony = !wlaczony;
        try {
            Files.writeString(PLIK, Boolean.toString(wlaczony));
        } catch (IOException e) {
            System.err.println("AutoRepair: nie mozna zapisac ustawien: " + e);
        }
    }

    private static void wczytaj() {
        try {
            if (Files.exists(PLIK)) wlaczony = Boolean.parseBoolean(Files.readString(PLIK).trim());
        } catch (IOException e) {
            System.err.println("AutoRepair: nie mozna wczytac ustawien: " + e);
        }
    }

    private void tick(MinecraftClient client) {
        while (klawiszGui.wasPressed()) client.setScreen(new AutoRepairScreen());
        while (klawiszPrzelacz.wasPressed()) {
            przelacz();
            if (client.player != null) {
                client.player.sendMessage(Text.literal("Auto Repair: " + (wlaczony ? "WŁ" : "WYŁ")), true);
            }
        }

        if (client.player == null || !client.player.isAlive()) return;

        double x = client.player.getX();
        double z = client.player.getZ();
        boolean wolno = Math.hypot(x - lastX, z - lastZ) < WOLNO;
        lastX = x;
        lastZ = z;
        wolneTicki = wolno ? wolneTicki + 1 : 0;

        int max = 0;
        int zostalo = 0;
        for (EquipmentSlot slot : SLOTY) {
            ItemStack item = client.player.getEquippedStack(slot);
            if (!item.isDamageable()) continue;
            max += item.getMaxDamage();
            zostalo += item.getMaxDamage() - item.getDamage();
        }
        if (max == 0 || zostalo > max * PROG) return;

        if (!wlaczony || wolneTicki < CHWILA_TICKI) return;

        long teraz = System.currentTimeMillis();
        if (teraz - ostatnio < COOLDOWN_MS) return;
        ostatnio = teraz;
        client.player.networkHandler.sendChatCommand("/repairall"); // na czacie: //repairall
    }
}
