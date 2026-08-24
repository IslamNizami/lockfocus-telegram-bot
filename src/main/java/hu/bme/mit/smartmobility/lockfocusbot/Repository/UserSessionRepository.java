package hu.bme.mit.smartmobility.lockfocusbot.Repository;



import hu.bme.mit.smartmobility.lockfocusbot.Model.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserSessionRepository extends JpaRepository<UserSession, Long> {
}
