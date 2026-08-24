package hu.bme.mit.smartmobility.lockfocusbot.config;

import hu.bme.mit.smartmobility.lockfocusbot.Service.LockFocusBot;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Component
public class BotInitializer {
    private final LockFocusBot bot;

    public BotInitializer(LockFocusBot bot) {
        this.bot = bot;
    }

    @EventListener({ContextRefreshedEvent.class})
    public void init() {
        try {
            System.out.println("⏳ Telegram bot is trying to connect to the server...");
            TelegramBotsApi telegramBotsApi = new TelegramBotsApi(DefaultBotSession.class);
            telegramBotsApi.registerBot(bot);
            System.out.println("✅ Telegram bot is connected successfully.");
        } catch (TelegramApiException e) {
            System.err.println("❌ Error while connecting:");
            e.printStackTrace();
        }
    }
}