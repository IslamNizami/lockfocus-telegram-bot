package hu.bme.mit.smartmobility.lockfocusbot.Model;


import hu.bme.mit.smartmobility.lockfocusbot.Enum.UserSessionState;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_sessions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSession {

    @Id
    private Long chatId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserSessionState state;

    @Column(nullable = false)
    private int strikeCount;

    private LocalDateTime sessionEnd;

    private LocalDateTime cooldownUntil;

    @Setter
    @Getter
    private LocalDateTime checkInDeadline;

}