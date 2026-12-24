package in.fyndo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import in.fyndo.matching.MatchWeights;

@SpringBootApplication
@EnableConfigurationProperties(MatchWeights.class)
public class FyndoApplication {
    public static void main(String[] args) {
        SpringApplication.run(FyndoApplication.class, args);
    }
}
