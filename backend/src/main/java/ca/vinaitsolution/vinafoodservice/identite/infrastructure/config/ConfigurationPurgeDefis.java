package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.planification.adaptateur.PurgeDefisPlanifieeAdaptateur;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import java.time.Duration;

/** Purge des défis du second facteur échus toutes les {@link #INTERVALLE} ; coupée par {@code purge-defis: false} (essais). */
@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("vinafood.second-facteur.purge-defis")
public class ConfigurationPurgeDefis implements SchedulingConfigurer {

    static final Duration INTERVALLE = Duration.ofMinutes(15);

    private final PurgeDefisPlanifieeAdaptateur purge;

    public ConfigurationPurgeDefis(RepertoireLocatairesActifs locataires, DefiSecondFacteurRepository defis, Horloge horloge) {
        this.purge = new PurgeDefisPlanifieeAdaptateur(locataires, defis, horloge);
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registre) {
        registre.addFixedDelayTask(purge::purger, INTERVALLE);
    }

    @Bean
    public PurgeDefisPlanifieeAdaptateur purgeDefisPlanifiee() {
        return purge;
    }
}
