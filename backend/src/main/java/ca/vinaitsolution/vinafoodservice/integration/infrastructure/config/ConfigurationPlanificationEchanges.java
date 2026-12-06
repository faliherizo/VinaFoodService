package ca.vinaitsolution.vinafoodservice.integration.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.integration.application.commande.ServirEchangesComptablesDusCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ServirEchangesComptablesDusGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ServirEchangesDusGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.planification.adaptateur.EchangesPlanifiesAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes.ProprietesEchanges;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

/**
 * Passages planifiés des échanges fournisseurs et comptables (VF-27) à la cadence {@code vinafood.echanges.intervalle} ; coupés par
 * {@code planification-active: false}.
 */
@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("vinafood.echanges.planification-active")
public class ConfigurationPlanificationEchanges implements SchedulingConfigurer {

    private final EchangesPlanifiesAdaptateur echanges;
    private final EchangesPlanifiesAdaptateur comptables;
    private final ProprietesEchanges proprietes;

    public ConfigurationPlanificationEchanges(RepertoireLocatairesActifs locataires, ServirEchangesDusGestionnaire service,
                                              ServirEchangesComptablesDusGestionnaire serviceComptable, ProprietesEchanges proprietes) {
        this.echanges = new EchangesPlanifiesAdaptateur(locataires, service);
        this.comptables = new EchangesPlanifiesAdaptateur(locataires, "integration.comptable",
                locataire -> serviceComptable.traiter(new ServirEchangesComptablesDusCommande(locataire)));
        this.proprietes = proprietes;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registre) {
        registre.addFixedDelayTask(echanges::servir, proprietes.intervalle());
        registre.addFixedDelayTask(comptables::servir, proprietes.intervalle());
    }
}
