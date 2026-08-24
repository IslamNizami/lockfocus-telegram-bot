package hu.bme.mit.smartmobility.lockfocusbot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class LockFocusBotApplication {

    public static void main(String[] args) {
        SpringApplication.run(LockFocusBotApplication.class, args);
    }

}
