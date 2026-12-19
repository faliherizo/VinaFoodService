package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire.PurgerJournalClesGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.planification.adaptateur.PurgeJournalClesPlanifieeAdaptateur;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.proprietes.ProprietesSynchronisation;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

/** Purge planifiée du journal des clés (VF-40) à la cadence {@code vinafood.synchronisation.intervalle} ; coupée par {@code purge-active: false}. */
@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("vinafood.synchronisation.purge-active")
public class ConfigurationPlanificationSynchronisation implements SchedulingConfigurer {

    private final PurgeJournalClesPlanifieeAdaptateur purge;
    private final ProprietesSynchronisation proprietes;

    public ConfigurationPlanificationSynchronisation(RepertoireLocatairesActifs locataires, PurgerJournalClesGestionnaire purge,
                                                     ProprietesSynchronisation proprietes) {
        this.purge = new PurgeJournalClesPlanifieeAdaptateur(locataires, purge);
        this.proprietes = proprietes;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registre) {
        registre.addFixedDelayTask(purge::purger, proprietes.intervalle());
    }

    @Bean
    public PurgeJournalClesPlanifieeAdaptateur purgeJournalClesPlanifiee() {
        return purge;
    }
}
