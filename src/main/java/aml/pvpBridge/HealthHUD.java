package aml.pvpBridge;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class HealthHUD {
    private final Map<UUID, Float> healthCache = new HashMap<>();

    public void onEndServerTick(MinecraftServer server) {
        Scoreboard scoreboard = server.getScoreboard();
        String objectiveName = "fractional_hp";

        // Grab or initialize our single global health display objective
        Objective objective = scoreboard.getObjective(objectiveName);
        if (objective == null) {
            objective = scoreboard.addObjective(
                    objectiveName,
                    ObjectiveCriteria.DUMMY, // Explicitly dummy so it doesn't auto-round integers
                    Component.literal(""),
                    ObjectiveCriteria.RenderType.INTEGER,
                    true,
                    BlankFormat.INSTANCE // Hides the vanilla integer number entirely
            );
            // Assign to the below-name display region
            scoreboard.setDisplayObjective(DisplaySlot.BELOW_NAME, objective);
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            float currentHealth = player.getHealth();
            UUID uuid = player.getUUID();

            if (!healthCache.containsKey(uuid) || Math.abs(healthCache.get(uuid) - currentHealth) > 0.02f) {
                healthCache.put(uuid, currentHealth);

                String healthText = String.format("%.1f ❤", currentHealth);
                Component dynamicTitle = Component.literal(healthText).withStyle(ChatFormatting.RED);

                objective.setDisplayName(dynamicTitle);

                scoreboard.getOrCreatePlayerScore(player, objective).set(0);
            }
        }
    }
}
