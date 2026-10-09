package edu.pace.laf.matching;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import edu.pace.laf.repositories.UserRepository;

/**
 * Wires the matching feature. The engine classes are plain Java (no Spring annotations)
 * so they can be unit tested directly; this is the only place they meet Spring.
 */
@Configuration
@EnableConfigurationProperties(MatchingProperties.class)
public class MatchingConfig {

    /**
     * Uses the Report repository adapter once it exists as a bean; until then falls back to a
     * placeholder that answers 503, so the application still starts for everyone else.
     */
    @Bean
    public MatchService matchService(ObjectProvider<MatchCandidateSource> sources, MatchingProperties properties) {
        return new MatchService(sources.getIfAvailable(NotConnectedCandidateSource::new), properties);
    }

    @Bean
    public CurrentUserResolver matchingCurrentUserResolver(UserRepository users) {
        return new CurrentUserResolver(users);
    }
}
