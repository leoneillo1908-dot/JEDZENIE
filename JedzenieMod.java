package pl.jedzenie;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

public class JedzenieMod implements ClientModInitializer {
    private static boolean enabled = false;
    /** Slot paska, który był wybrany przed włączeniem (przywracamy go po wyłączeniu). */
    private static int prevSlot = -1;

    @Override
    public void onInitializeClient() {
        // /jedzenie = włącz / wyłącz
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("jedzenie").executes(ctx -> {
                    enabled = !enabled;
                    ctx.getSource().sendFeedback(Text.literal(enabled
                            ? "§6[Jedzenie] §aWŁĄCZONE§f - jem złote jabłka. Wpisz /jedzenie, aby wyłączyć."
                            : "§6[Jedzenie] §cWYŁĄCZONE"));
                    return 1;
                })));

        ClientTickEvents.END_CLIENT_TICK.register(JedzenieMod::tick);
    }

    private static void msg(ClientPlayerEntity p, String s) {
        p.sendMessage(Text.literal("§6[Jedzenie] §f" + s), false);
    }

    private static void restoreSlot(ClientPlayerEntity p) {
        if (prevSlot >= 0 && p != null) {
            p.getInventory().selectedSlot = prevSlot;
        }
        prevSlot = -1;
    }

    private static void tick(MinecraftClient c) {
        ClientPlayerEntity p = c.player;
        if (!enabled) {
            if (prevSlot >= 0) restoreSlot(p);
            return;
        }
        if (p == null || c.world == null || c.interactionManager == null) return;
        if (c.currentScreen != null) return; // czat / ekwipunek otwarty - pauza
        if (p.isUsingItem()) return;         // właśnie jemy

        // 1) jabłko w drugiej ręce, 2) w głównej ręce, 3) gdziekolwiek na pasku
        Hand hand = null;
        if (p.getOffHandStack().isOf(Items.GOLDEN_APPLE)) {
            hand = Hand.OFF_HAND;
        } else if (p.getMainHandStack().isOf(Items.GOLDEN_APPLE)) {
            hand = Hand.MAIN_HAND;
        } else {
            PlayerInventory inv = p.getInventory();
            for (int i = 0; i < 9; i++) {
                if (inv.getStack(i).isOf(Items.GOLDEN_APPLE)) {
                    if (prevSlot < 0) prevSlot = inv.selectedSlot;
                    inv.selectedSlot = i;
                    hand = Hand.MAIN_HAND;
                    break;
                }
            }
        }

        if (hand == null) {
            enabled = false;
            msg(p, "Brak złotych jabłek (w rękach ani na pasku). Wyłączono.");
            return;
        }
        c.interactionManager.interactItem(p, hand);
    }
}
