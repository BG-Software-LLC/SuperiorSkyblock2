package com.bgsoftware.superiorskyblock.player;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.threads.BukkitExecutor;
import com.bgsoftware.superiorskyblock.player.chat.PlayerChat;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Asks a player to write a text in the first line of a sign.
 * The server only accepts the text of signs that exist, so a real one is placed next to the player for a moment.
 * Must be used from the main thread.
 */
public class SignInput {

    private static final Map<UUID, SignInput> INPUTS = new HashMap<>();
    // The sign is removed after this time, in case the client never answers.
    private static final long TIMEOUT_TICKS = 20L * 60;

    // Both are null when the server doesn't support opening signs.
    @Nullable
    private static final Material SIGN_TYPE = Material.getMaterial("OAK_SIGN");
    @Nullable
    private static final Method OPEN_SIGN = getOpenSignMethod();

    private final Block block;
    private final Consumer<String> onInput;

    private SignInput(Block block, Consumer<String> onInput) {
        this.block = block;
        this.onInput = onInput;
    }

    /**
     * @param lines The text of the other lines of the sign.
     * @return Whether the sign was opened. If not, the text should be asked in another way.
     */
    public static boolean open(Player player, List<String> lines, Consumer<String> onInput) {
        cancel(player);

        Block block = SIGN_TYPE == null || OPEN_SIGN == null ? null : findAirBlock(player);
        if (block == null)
            return false;

        SignInput signInput = new SignInput(block, onInput);
        INPUTS.put(player.getUniqueId(), signInput);

        try {
            // shortcut: the sign stays in the world if the server crashes while a player writes, use packets if it matters
            block.setType(SIGN_TYPE, false);

            Sign sign = (Sign) block.getState();
            for (int i = 0; i < lines.size() && i < 3; ++i)
                sign.setLine(i + 1, lines.get(i));
            sign.update(true, false);

            OPEN_SIGN.invoke(player, block.getState());
        } catch (Throwable error) {
            Log.error(error, "Couldn't open a sign for ", player.getName(), ", using the chat instead:");
            cancel(player);
            return false;
        }

        // The other players must not see the sign.
        BukkitExecutor.sync(() -> {
            if (INPUTS.get(player.getUniqueId()) != signInput)
                return;
            for (Player otherPlayer : block.getWorld().getPlayers()) {
                if (!otherPlayer.equals(player))
                    otherPlayer.sendBlockChange(block.getLocation(), Material.AIR, (byte) 0);
            }
        }, 1L);

        BukkitExecutor.sync(() -> {
            if (INPUTS.get(player.getUniqueId()) == signInput)
                cancel(player);
        }, TIMEOUT_TICKS);

        return true;
    }

    /**
     * Same as {@link #open}, but the text is asked in the chat when the sign cannot be opened.
     * Any menu of the player must be closed before.
     */
    public static void openOrUseChat(Player player, List<String> lines, Runnable chatRequest, Consumer<String> onInput) {
        // The client must close the menu before it can open the sign.
        BukkitExecutor.sync(() -> {
            if (player.isOnline() && !open(player, lines, onInput))
                useChat(player, chatRequest, onInput);
        }, 1L);
    }

    public static void useChat(Player player, Runnable chatRequest, Consumer<String> onInput) {
        chatRequest.run();
        PlayerChat.listen(player, message -> {
            PlayerChat.remove(player);
            // The chat is not on the main thread.
            BukkitExecutor.sync(() -> onInput.accept(message));
            return true;
        });
    }

    /**
     * @return Whether the sign was opened by this class.
     */
    public static boolean handleSignChange(Player player, Block block, String[] lines) {
        SignInput signInput = INPUTS.get(player.getUniqueId());
        if (signInput == null || !signInput.block.equals(block))
            return false;

        String text = lines[0] == null ? "" : lines[0].trim();

        // The server is still using the sign at this point.
        BukkitExecutor.sync(() -> {
            if (INPUTS.get(player.getUniqueId()) == signInput) {
                cancel(player);
                signInput.onInput.accept(text);
            }
        }, 1L);

        return true;
    }

    public static boolean isInputSign(Block block) {
        return !INPUTS.isEmpty() && INPUTS.values().stream().anyMatch(signInput -> signInput.block.equals(block));
    }

    public static void cancel(Player player) {
        SignInput signInput = INPUTS.remove(player.getUniqueId());
        if (signInput != null)
            signInput.removeSign();
    }

    public static void cancelAll() {
        new ArrayList<>(INPUTS.values()).forEach(SignInput::removeSign);
        INPUTS.clear();
    }

    private void removeSign() {
        if (this.block.getType() == SIGN_TYPE)
            this.block.setType(Material.AIR, false);
    }

    @Nullable
    private static Block findAirBlock(Player player) {
        Block playerBlock = player.getLocation().getBlock();
        // The sign must be close to the player, but not inside of them.
        for (int y : new int[]{3, 2, -1, -2, 4}) {
            for (int x : new int[]{0, 1, -1}) {
                for (int z : new int[]{0, 1, -1}) {
                    Block block = playerBlock.getRelative(x, y, z);
                    if (block.getType() == Material.AIR)
                        return block;
                }
            }
        }
        return null;
    }

    @Nullable
    private static Method getOpenSignMethod() {
        try {
            return Player.class.getMethod("openSign", Sign.class);
        } catch (NoSuchMethodException error) {
            return null;
        }
    }

}
