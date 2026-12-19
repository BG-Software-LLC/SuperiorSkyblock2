package com.bgsoftware.superiorskyblock.external.ui;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.service.message.IMessageComponent;
import com.bgsoftware.superiorskyblock.core.Text;
import com.bgsoftware.superiorskyblock.core.messages.MessageContent;
import net.md_5.bungee.api.chat.BaseComponent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public abstract class BaseUIProvider implements UIProvider {

    @Override
    public abstract IMessageComponent createActionBarComponent(@Nullable String message);

    @Override
    public abstract IMessageComponent createComplexMessageComponent(@Nullable BaseComponent[] components,
                                                                    IMessageComponent.Audience audience);

    @Override
    public abstract IMessageComponent createComplexMessageComponent(@Nullable String message, @Nullable String command,
                                                                    @Nullable String suggest, @Nullable String tooltip,
                                                                    IMessageComponent.Audience audience);

    @Override
    public IMessageComponent createRawMessageComponent(@Nullable String message, IMessageComponent.Audience audience) {
        return createComplexMessageComponent(message, null, null, null, audience);
    }

    @Override
    public abstract IMessageComponent createTitleComponent(@Nullable String titleMessage, @Nullable String subtitleMessage,
                                                           int fadeIn, int stay, int fadeOut);

    protected static boolean checkAudienceMismatch(IMessageComponent.Audience audience, @Nullable Player player) {
        return (audience == IMessageComponent.Audience.CONSOLE && player != null) ||
                (audience == IMessageComponent.Audience.PLAYERS && player == null);
    }

    protected static abstract class BaseMessageComponent implements IMessageComponent {

        protected final Type type;
        protected final Audience audience;
        protected final MessageContent messageContent;

        protected BaseMessageComponent(Type type, Audience audience, @Nullable String content) {
            this.type = type;
            this.audience = audience;
            this.messageContent = Text.isBlank(content) ? MessageContent.EMPTY : MessageContent.parse(content);
        }

        @Override
        public final Type getType() {
            return this.type;
        }

        @Override
        public final Audience getAudience() {
            return this.audience;
        }

        @Override
        public final String getMessage() {
            return this.messageContent.getContent(null).orElse("");
        }

        @Override
        public final String getMessage(Object... args) {
            return this.messageContent.getContent(null, args).orElse("");
        }

        @Override
        public abstract void sendMessage(CommandSender sender, Object... args);

    }

}
