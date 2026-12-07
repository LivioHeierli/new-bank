package ch.bbw;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composition Root: Hier (und nur hier) wird die Domäne mit Spring verbunden.
 * Bank und die übrigen Domänenklassen bleiben reines Java ohne Spring-Annotationen.
 */
@Configuration
public class BankConfig {

    @Bean
    public Bank bank() {
        return Bank.getInstance();
    }
}