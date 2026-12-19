package com.example.totemslot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TotemSlotMod implements ClientModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger("TotemSlot");

    /** 11 = 3-я ячейка верхнего ряда основного инвентаря. */
    private static final int TARGET_INV_INDEX = 11;
    private static final int COOLDOWN_TICKS = 5;
    private static final int MENU_MIN_SAFE = 9;
    private static final int MENU_MAX_SAFE = 44;

    private int cooldown = 0;
    private boolean loggedOnce = false;

    @Override
    public void onInitializeClient() {
        LOGGER.info("[TotemSlot] client init OK");
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private static int toMenuSlot(int invIndex) {
        return invIndex <= 8 ? 36 + invIndex : invIndex;
    }

    private static boolean isSafeMenuSlot(int menuSlot) {
        return menuSlot >= MENU_MIN_SAFE && menuSlot <= MENU_MAX_SAFE;
    }

    private void onTick(Minecraft client) {
        if (cooldown > 0) { cooldown--; return; }

        LocalPlayer player = client.player;
        if (player == null || client.gameMode == null) return;
        if (!(client.screen instanceof InventoryScreen)) return;

        if (!loggedOnce) {
            LOGGER.info("[TotemSlot] inventory opened, tick active");
            loggedOnce = true;
        }

        InventoryMenu menu = player.inventoryMenu;
        if (player.containerMenu != menu) return;
        if (!menu.getCarried().isEmpty()) return;

        int targetMenu = toMenuSlot(TARGET_INV_INDEX);
        if (!isSafeMenuSlot(targetMenu)) return;

        ItemStack targetStack = player.getInventory().getItem(TARGET_INV_INDEX);
        // ВАЖНО: переносим только в ПУСТОЙ слот (или если там уже тотем — ничего не делаем)
        if (targetStack.is(Items.TOTEM_OF_UNDYING)) return;
        if (!targetStack.isEmpty()) return;

        int sourceInv = -1;
        for (int i = 0; i < 36; i++) {
            if (i == TARGET_INV_INDEX) continue;
            if (player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                sourceInv = i;
                break;
            }
        }
        if (sourceInv < 0) return;

        int sourceMenu = toMenuSlot(sourceInv);
        if (!isSafeMenuSlot(sourceMenu)) return;
        if (!menu.getSlot(sourceMenu).getItem().is(Items.TOTEM_OF_UNDYING)) return;

        LOGGER.info("[TotemSlot] moving totem inv {} (menu {}) -> inv {} (menu {})",
                sourceInv, sourceMenu, TARGET_INV_INDEX, targetMenu);

        int id = menu.containerId;
        client.gameMode.handleInventoryMouseClick(id, sourceMenu, 0, ClickType.PICKUP, player);
        client.gameMode.handleInventoryMouseClick(id, targetMenu, 0, ClickType.PICKUP, player);
        if (!menu.getCarried().isEmpty()) {
            client.gameMode.handleInventoryMouseClick(id, sourceMenu, 0, ClickType.PICKUP, player);
        }

        cooldown = COOLDOWN_TICKS;
    }
}
