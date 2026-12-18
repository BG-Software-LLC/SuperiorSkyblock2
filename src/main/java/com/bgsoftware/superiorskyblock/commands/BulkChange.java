package com.bgsoftware.superiorskyblock.commands;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.Text;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.player.PlayerLocales;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Applies a change to multiple targets (islands or players) and summarizes the result to the executor:
 * how many targets the change was applied to, and which targets were skipped and why.
 */
public class BulkChange<T> {

    private static final int MAX_LISTED_NAMES = 20;

    private final int targetsCount;
    private final List<String> appliedTargets = new LinkedList<>();
    private final Map<ChangeResult, List<String>> skippedTargets = new LinkedHashMap<>();

    private final Message summaryMessage;
    @Nullable
    private final Message skippedMessage;
    @Nullable
    private final Message skippedConsoleMessage;

    public static BulkChange<Island> ofIslands(Collection<Island> islands, Function<Island, ChangeResult> action) {
        return new BulkChange<>(islands, action, BulkChange::getIslandName, Message.ISLANDS_CHANGE_SUMMARY,
                Message.ISLANDS_CHANGE_SKIPPED, Message.ISLANDS_CHANGE_SKIPPED_CONSOLE);
    }

    public static BulkChange<SuperiorPlayer> ofPlayers(Collection<SuperiorPlayer> players, Consumer<SuperiorPlayer> action) {
        return new BulkChange<>(players, player -> {
            action.accept(player);
            return ChangeResult.APPLIED;
        }, SuperiorPlayer::getName, Message.PLAYERS_CHANGE_SUMMARY, null, null);
    }

    private BulkChange(Collection<T> targets, Function<T, ChangeResult> action, Function<T, String> nameFunction,
                       Message summaryMessage, @Nullable Message skippedMessage,
                       @Nullable Message skippedConsoleMessage) {
        this.targetsCount = targets.size();
        this.summaryMessage = summaryMessage;
        this.skippedMessage = skippedMessage;
        this.skippedConsoleMessage = skippedConsoleMessage;

        for (T target : targets) {
            ChangeResult result = action.apply(target);
            String targetName = nameFunction.apply(target);
            if (result.isApplied()) {
                this.appliedTargets.add(targetName);
            } else {
                this.skippedTargets.computeIfAbsent(result, r -> new LinkedList<>()).add(targetName);
            }
        }
    }

    public boolean hasApplied() {
        return !this.appliedTargets.isEmpty();
    }

    public int getAppliedCount() {
        return this.appliedTargets.size();
    }

    /**
     * Sends the summary to the executor.
     *
     * @param args The arguments of the command: args[1] is the sub-command, args[2] the target, and the rest
     *             are the values of the change, which are listed next to the sub-command.
     */
    public void sendSummary(CommandSender sender, String[] args) {
        Locale locale = PlayerLocales.getLocale(sender);

        // Both messages are sent through Message#send(CommandSender, Object...), so AttemptPlayerSendMessageEvent
        // is called for player executors, like for any other message.

        if (!this.summaryMessage.isEmpty(locale)) {
            int skippedCount = this.targetsCount - this.appliedTargets.size();
            this.summaryMessage.send(sender, args[1], this.appliedTargets.size(), this.targetsCount,
                    skippedCount, joinNames(this.appliedTargets, ", ", locale),
                    joinNames(this.appliedTargets, "\n", locale), getChangeDescription(args));
        }

        if (this.skippedTargets.isEmpty())
            return;

        // Tooltips are not shown in the console, therefore it has its own message.
        Message skippedMessage = sender instanceof Player ? this.skippedMessage : this.skippedConsoleMessage;

        this.skippedTargets.forEach((result, targetNames) -> skippedMessage.send(sender, targetNames.size(),
                result.getReason(locale), joinNames(targetNames, ", ", locale), joinNames(targetNames, "\n", locale)));
    }

    private static String getChangeDescription(String[] args) {
        // The sub-command followed by the values of the change, without the target.
        StringBuilder description = new StringBuilder(args[1]);
        for (int i = 3; i < args.length; ++i)
            description.append(' ').append(args[i]);
        return description.toString();
    }

    private static String joinNames(List<String> names, String separator, Locale locale) {
        if (names.size() <= MAX_LISTED_NAMES)
            return String.join(separator, names);

        String listedNames = String.join(separator, names.subList(0, MAX_LISTED_NAMES));
        String moreNames = Message.CHANGE_TARGETS_MORE.getMessage(locale, names.size() - MAX_LISTED_NAMES);
        return Text.isBlank(moreNames) ? listedNames : listedNames + separator + moreNames;
    }

    private static String getIslandName(Island island) {
        // Stripped names, so a colored island name doesn't color the names listed after it.
        if (!island.getStrippedName().isEmpty())
            return island.getStrippedName();

        SuperiorPlayer owner = island.getOwner();
        return owner == null ? island.getUniqueId().toString() : owner.getName();
    }

}
