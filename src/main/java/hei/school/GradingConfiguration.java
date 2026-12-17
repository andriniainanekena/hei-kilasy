package hei.school;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GradingConfiguration {

    @Bean
    public GradingService gradingService(GradingRepository repository, List<GradeNotifier> notifiers) {
        return new GradingService(repository, notifiers);
    }
}
