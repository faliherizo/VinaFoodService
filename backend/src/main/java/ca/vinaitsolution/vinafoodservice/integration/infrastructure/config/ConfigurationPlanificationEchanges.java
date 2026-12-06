package ca.vinaitsolution.vinafoodservice.integration.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ServirEchangesDusGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.planification.adaptateur.EchangesPlanifiesAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes.ProprietesEchanges;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

/** Passage planifié des échanges à la cadence {@code vinafood.echanges.intervalle} ; coupé par {@code planification-active: false}. */
@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("vinafood.echanges.planification-active")
public class ConfigurationPlanificationEchanges implements SchedulingConfigurer {

    private final EchangesPlanifiesAdaptateur echanges;
    private final ProprietesEchanges proprietes;

    public ConfigurationPlanificationEchanges(RepertoireLocatairesActifs locataires, ServirEchangesDusGestionnaire service,
                                              ProprietesEchanges proprietes) {
        this.echanges = new EchangesPlanifiesAdaptateur(locataires, service);
        this.proprietes = proprietes;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registre) {
        registre.addFixedDelayTask(echanges::servir, proprietes.intervalle());
    }
}
