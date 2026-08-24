package hu.bme.mit.smartmobility.lockfocusbot.Service;

import hu.bme.mit.smartmobility.lockfocusbot.Enum.UserSessionState;
import hu.bme.mit.smartmobility.lockfocusbot.Model.UserSession;
import hu.bme.mit.smartmobility.lockfocusbot.Repository.QuestionRepository;
import hu.bme.mit.smartmobility.lockfocusbot.Repository.UserSessionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.time.Duration;
import java.time.LocalDateTime;


@Slf4j
@Service
public class LockFocusBot extends TelegramLongPollingBot {

    @Value("${bot.username}")
    private String botUsername;

    private final UserSessionRepository userSessionRepository;
    private final HostService hostService;
    private final QuestionRepository questionRepository;

    public LockFocusBot(@Value("${bot.token}") String botToken,
                        UserSessionRepository userSessionRepository,
                        HostService hostService,
                        QuestionRepository questionRepository) {
        super(botToken);
        this.userSessionRepository = userSessionRepository;
        this.hostService = hostService;
        this.questionRepository = questionRepository;
    }

    @Override
    public String getBotUsername(){
        return botUsername;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            handleIncomingMessage(update.getMessage().getChatId(), update.getMessage().getText().trim());
        } else if (update.hasCallbackQuery()) {
            handleCallbackQuery(update.getCallbackQuery());
        }
    }

    private void handleIncomingMessage(Long chatId, String text){
        UserSession session = getOrCreateSession(chatId);

        if(text.startsWith("/start") || text.startsWith("/help")){
            sendHelpMessage(chatId,session);
        }else if (text.startsWith("/focus")){
            handleFocusCommand(chatId,session,text);
        }else if (text.startsWith("/status")){
            sendStatusMessage(chatId, session);
        }else if (text.startsWith("/unlock")){
            handleUnlockCommand(chatId,session);
        }else{
            sendMessage(chatId, "Invalid command. To see the valid commands type /help.");
        }
    }

    private void handleFocusCommand(Long chatId, UserSession session, String text){
        if(session.getState() == UserSessionState.LOCKED){
            sendMessage(chatId,"System is in block! First you have to answer the question correctly by typing /unlock.");
            return;
        }

        if(session.getState() == UserSessionState.FOCUSED){
            sendMessage(chatId, "You are in focus mode. Ending period: " + session.getSessionEnd());
            return;
        }

        String[] parts = text.split("\\s+");
        int minutes = 30;

        if(parts.length > 1){
            try{
                minutes = Integer.parseInt(parts[1]);
                if(minutes <= 0 || minutes > 480){
                    sendMessage(chatId,"Time period must be between 1 and 480 minutes.");
                    return;
                }
            }catch (NumberFormatException e){
                sendMessage(chatId,"Format is not correct. Example: '/focus 45'");
                return;
            }
        }

        session.setState(UserSessionState.FOCUSED);
        session.setStrikeCount(0);
        session.setSessionEnd(LocalDateTime.now().plusMinutes(minutes));
        userSessionRepository.save(session);

        sendMessage(chatId, String.format(
                "🚀 *Focus mode started!*\n\n" +
                        "⏱ *Time:* %d minutes\n" +
                        "⚠️ *Rule:* You must answer the warnings coming in random times in 2 minutes.\n" +
                        "2 Fail = Websites will be blocked automatically!", minutes));

    }

    private void sendStatusMessage(Long chatId, UserSession session) {
        String msg = String.format(
                "📊 *Your Status:*\n\n" +
                        "🔹 State: `%s`\n" +
                        "🔹 Strike count: `%d/2`\n" +
                        "🔹 End of Session: `%s`",
                session.getState().name(),
                session.getStrikeCount(),
                session.getSessionEnd() != null ? session.getSessionEnd().toString() : "No session."
        );
        sendMessage(chatId, msg);
    }

    private void sendHelpMessage(Long chatId, UserSession session) {
        String help = "🎯 *LockFocusBot Management Panel*\n\n" +
                "📌 *Commands:*\n" +
                "• `/focus <minutes>` - Starts a focus session (e.g. `/focus 90`)\n" +
                "• `/status` - Shows the current status and strikes\n" +
                "• `/unlock` - Requires a technical question to unlock\n" +
                "• `/help` - Shows this guide\n\n" +
                "💡 *Status:* `" + session.getState().name() + "`";
        sendMessage(chatId, help);
    }

    public void sendMessage(Long chatId, String text){
        SendMessage message = SendMessage.builder()
                .chatId(chatId.toString())
                .text(text)
                .parseMode("Markdown")
                .build();
        try{
            execute(message);
        }catch (TelegramApiException e){
            log.error("Error while sending Telegram message: ",e);
        }
    }

    private UserSession getOrCreateSession(Long chatId) {
        return userSessionRepository.findById(chatId).orElseGet(() -> {
            UserSession newSession = UserSession.builder()
                    .chatId(chatId)
                    .state(UserSessionState.IDLE)
                    .strikeCount(0)
                    .build();
            return userSessionRepository.save(newSession);
        });
    }

    public void sendCheckInMessage(Long chatId) {
        org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup markup =
                new org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup();

        org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton button =
                new org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton();
        button.setText("I am here. ✅");
        button.setCallbackData("CHECKIN_CONFIRM");

        markup.setKeyboard(java.util.List.of(java.util.List.of(button)));

        SendMessage message = SendMessage.builder()
                .chatId(chatId.toString())
                .text("👀 *Focus Check!*\nAre you working? You have 2 minutes to confirm:")
                .replyMarkup(markup)
                .parseMode("Markdown")
                .build();
        try {
            execute(message);
        } catch (TelegramApiException e) {
            log.error("Error while sending the check-in message: ", e);
        }
    }

    private void handleCallbackQuery(org.telegram.telegrambots.meta.api.objects.CallbackQuery callbackQuery) {
        Long chatId = callbackQuery.getMessage().getChatId();
        String data = callbackQuery.getData();
        UserSession session = getOrCreateSession(chatId);

        if ("CHECKIN_CONFIRM".equals(data)) {
            if (session.getState() == UserSessionState.AWAITING_CHECKIN) {
                session.setState(UserSessionState.FOCUSED);
                session.setCheckInDeadline(null);
                userSessionRepository.save(session);

                sendMessage(chatId, "👍 Great! Focus mode is going on.");
            } else {
                sendMessage(chatId, "ℹ️ This check-in is not active.");
            }
        }
        else if (data != null && data.startsWith("ANS_")){
            if(session.getState() != UserSessionState.LOCKED){
                sendMessage(chatId,"Your block is opened or not active.");
                return;
            }
// Data format: ANS_{questionId}_{selectedIndex}
            String[] parts = data.split("_");
            Long questionId = Long.parseLong(parts[1]);
            int selectedIndex = Integer.parseInt(parts[2]);

            var questionOpt = questionRepository.findById(questionId);
            if (questionOpt.isPresent()) {
                var question = questionOpt.get();
                if(question.getCorrectOptionIndex() == selectedIndex){
                    session.setState(UserSessionState.IDLE);
                    session.setStrikeCount(0);
                    session.setCooldownUntil(null);
                    userSessionRepository.save(session);

                    hostService.unblockDomains();
                    sendMessage(chatId,"Correct answer! Block is opened. You can reach out to social media.");
                }else{
                    session.setCooldownUntil(LocalDateTime.now().plusMinutes(5));
                    userSessionRepository.save(session);

                    sendMessage(chatId,"Wrong answer.\n As a punishment you have to wait 5 minutes. Type /unlock again after 5 minutes.");
                }
            }
        }
    }

    private void handleUnlockCommand(Long chatId, UserSession session) {
        if (session.getState() != UserSessionState.LOCKED) {
            sendMessage(chatId, "ℹ️ The system is not currently locked. Type /focus to start a focus session.");
            return;
        }

        // Check whether the cooldown period has expired
        if (session.getCooldownUntil() != null && LocalDateTime.now().isBefore(session.getCooldownUntil())) {
            java.time.Duration duration = java.time.Duration.between(LocalDateTime.now(), session.getCooldownUntil());
            sendMessage(chatId, "⏳ Penalty time! You have to wait " + duration.toMinutes() + " minutes and " + (duration.getSeconds() % 60) + " seconds before requesting the next question.");
            return;
        }

        // Get a random question from the database
        var optionalQuestion = questionRepository.findRandomQuestion();
        if (optionalQuestion.isEmpty()) {
            sendMessage(chatId, "⚠️ The question database is empty. Please check the database.");
            return;
        }

        var question = optionalQuestion.get();
        var markup = new org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup();
        java.util.List<java.util.List<org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton>> rows = new java.util.ArrayList<>();

        // Add the options as buttons (A, B, C, D)
        char[] labels = {'A', 'B', 'C', 'D'};
        for (int i = 0; i < question.getOptions().size(); i++) {
            var button = new org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton();
            button.setText(labels[i] + ") " + question.getOptions().get(i));
            // Store the question ID and selected option in the callback data: "ANS_id_index"
            button.setCallbackData("ANS_" + question.getId() + "_" + i);

            rows.add(java.util.List.of(button)); // Display each button on a new row
        }

        markup.setKeyboard(rows);

        SendMessage message = SendMessage.builder()
                .chatId(chatId.toString())
                .text("🧠 *Question to Unlock the System:*\n\n" + question.getQuestionText())
                .replyMarkup(markup)
                .parseMode("Markdown")
                .build();
        try {
            execute(message);
        } catch (TelegramApiException e) {
            log.error("Error while sending the question: ", e);
        }
    }

}
