package aml.pvpBridge;

import com.mojang.authlib.GameProfile;
import me.senseiwells.puppet.PuppetPlayer;
import me.senseiwells.puppet.action.ActionModifier;
import me.senseiwells.puppet.action.impl.AttackAction;
import me.senseiwells.puppet.extensions.PlayerActionsExtension;
import net.casual.arcade.npc.FakePlayer;
import net.casual.arcade.npc.ai.NPCInput;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.concurrent.CompletableFuture;

public class PuppetBridge {
    private PuppetPlayer player;
    private Input input;

    private PuppetBridge(PuppetPlayer player) {
        this.player = player;
        registerRespawnListener();
    }

    // public PvpPuppetPlayer getPlayer() {
    //     return player;
    // }

    private void registerRespawnListener() {
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (oldPlayer == this.player && newPlayer instanceof PuppetPlayer newPuppet) {
                this.player = newPuppet;
                // System.err.println("[PvpBridge] PuppetBridge automatically re-linked to respawned player instance.");
            }
        });
    }

    public static CompletableFuture<PuppetBridge> spawn(MinecraftServer server, ServerLevel level, GameProfile gameProfile, Vec3 pos, Vec2 rot) {
        // Arcade handles creation and network join synchronously on join().join()
        return FakePlayer.Companion.join(server, gameProfile, PuppetPlayer::new)
                // .orTimeout(10, TimeUnit.SECONDS)
                .thenApplyAsync(player -> {
                    if (player == null) {
                        throw new IllegalStateException("FakePlayer join returned null for " + gameProfile.name());
                    }
                    player.teleportTo(
                            level,
                            pos.x, pos.y, pos.z,
                            Collections.emptySet(),
                            rot.y, rot.x,
                            true
                    );
                    server.getPlayerList().broadcastSystemMessage(
                            Component.literal("Bot " + gameProfile.name() + " successfully joined the arena."),
                            false
                    );
                    return new PuppetBridge(player);
                }, server)
                .exceptionally(throwable -> {
                    System.err.println("[PvpBridge] Failed to spawn bot " + gameProfile.name() + ": " + throwable.getMessage());
                    return null;
                });
    }

    public void applyInput(PuppetInput input) {
        NPCInput playerInput = player.getInput();
        playerInput.setForward(input.forward());
        playerInput.setBackward(input.backward());
        playerInput.setLeft(input.left());
        playerInput.setRight(input.right());
        playerInput.setJump(input.jump());
        playerInput.setShift(input.shift());
        playerInput.setSprint(input.sprint());


        float yaw = player.getYRot() + input.deltaYaw();
        float pitch = player.getXRot() + input.deltaPitch();
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.setYHeadRot(yaw);
        player.setYBodyRot(yaw);

        try {
            // playerActions.run(new SprintAction(input.sprint()));
            //playerActions.run(new SneakAction(input.shift()));
            // playerActions.run(new JumpAction(input.jump() ? ActionModifier.Hold : ActionModifier.Release));
            // if (input.attack()) {
            //     PlayerActionsExtension.getActions(player).tick$me_senseiwells_PuppetPlayers();
            // }
            PlayerActionsExtension.getActions(player).run(new AttackAction(input.attack() ? ActionModifier.Hold : ActionModifier.Release));
            // playerActions.run(new )
        } catch(Exception e) {
            PvpBridge.server.execute(() -> {
                throw e;
            });
        }
        // playerActions.setAttacking(input.attack());
    }

    public void getSelfObservation() {
        float attackCooldown = player.getAttackStrengthScale(0.5f);
        float health = player.getHealth();
        float yaw = player.getYRot();
        float pitch = player.getXRot();
    }
}
