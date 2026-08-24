package hu.bme.mit.smartmobility.lockfocusbot.Scheduler;

import hu.bme.mit.smartmobility.lockfocusbot.Enum.UserSessionState;
import hu.bme.mit.smartmobility.lockfocusbot.Model.UserSession;
import hu.bme.mit.smartmobility.lockfocusbot.Repository.UserSessionRepository;
import hu.bme.mit.smartmobility.lockfocusbot.Service.HostService;
import hu.bme.mit.smartmobility.lockfocusbot.Service.LockFocusBot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Slf4j
@Component
@RequiredArgsConstructor
public class FocusScheduler {

    private final UserSessionRepository userSessionRepository;
    private final LockFocusBot bot;
    private final HostService hostService;
    private final Random random = new Random();

    @Scheduled(fixedRate = 10000) // Checks every 10 seconds, but makes decisions based on the exact time
    public void monitorSessions() {
        List<UserSession> activeSessions = userSessionRepository.findAll();
        LocalDateTime now = LocalDateTime.now();

        for (UserSession session : activeSessions) {

            if (session.getState() == UserSessionState.FOCUSED) {
                // End the session if the time is up
                if (session.getSessionEnd() != null && now.isAfter(session.getSessionEnd())) {
                    session.setState(UserSessionState.IDLE);
                    session.setStrikeCount(0);
                    session.setCheckInDeadline(null);
                    userSessionRepository.save(session);
                    bot.sendMessage(session.getChatId(), "🎉 *Congratulations!* Your focus session has been completed.");
                    continue;
                }

                if (random.nextInt(100) < 10) {
                    session.setState(UserSessionState.AWAITING_CHECKIN);
                    session.setCheckInDeadline(now.plusMinutes(2));
                    userSessionRepository.save(session);
                    bot.sendCheckInMessage(session.getChatId());
                }

            } else if (session.getState() == UserSessionState.AWAITING_CHECKIN) {
                if (session.getCheckInDeadline() != null && now.isBefore(session.getCheckInDeadline())) {
                    continue;
                }

                int newStrikes = session.getStrikeCount() + 1;
                session.setStrikeCount(newStrikes);
                session.setCheckInDeadline(null);

                if (newStrikes >= 2) {
                    session.setState(UserSessionState.LOCKED);
                    userSessionRepository.save(session);

                    hostService.blockDomains(); // Websites are blocked

                    bot.sendMessage(session.getChatId(),
                            "🚨 *Attention! You missed the second check-in as well!*\n\n" +
                                    "🔒 Websites have been blocked!\n" +
                                    "Type `/unlock` to unlock.");
                } else {
                    session.setState(UserSessionState.FOCUSED);
                    userSessionRepository.save(session);

                    bot.sendMessage(session.getChatId(),
                            "⚠️ *Warning (Strike 1/2)!* You did not respond within 2 minutes.\n" +
                                    "The system will be locked if you miss the next check-in!");
                }
            }
        }
    }
}