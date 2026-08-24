package hu.bme.mit.smartmobility.lockfocusbot.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import hu.bme.mit.smartmobility.lockfocusbot.Model.Question;
import hu.bme.mit.smartmobility.lockfocusbot.Repository.QuestionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final QuestionRepository questionRepository;

    @Override
    public void run(String... args) {
        if (questionRepository.count() == 0) {
            log.info("Sual bazası boşdur. 'questions.json' faylından yüklənir...");
            ObjectMapper mapper = new ObjectMapper();
            try (InputStream inputStream = new ClassPathResource("questions.json").getInputStream()) {
                List<Question> questions = mapper.readValue(
                        inputStream,
                        new TypeReference<List<Question>>() {}
                );

                questionRepository.saveAll(questions);
                log.info("Uğurla {} ədəd sual bazaya yükləndi.", questions.size());
            } catch (Exception e) {
                log.error("Sualları JSON-dan yükləyərkən xəta baş verdi: ", e);
            }
        }
    }
}