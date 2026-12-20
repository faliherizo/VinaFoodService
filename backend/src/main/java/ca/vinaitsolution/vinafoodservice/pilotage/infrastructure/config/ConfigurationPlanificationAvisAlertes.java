package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.EmettreAvisAlertesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.EmettreAvisAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.planification.adaptateur.AvisAlertesPlanifiesAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.proprietes.ProprietesAvisAlertes;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

/** Passage planifié des avis d'alertes aux abonnés (VF-50) ; coupé par {@code vinafood.pilotage.avis-alertes.active: false}. */
@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("vinafood.pilotage.avis-alertes.active")
public class ConfigurationPlanificationAvisAlertes implements SchedulingConfigurer {

    private final AvisAlertesPlanifiesAdaptateur avis;
    private final ProprietesAvisAlertes proprietes;

    public ConfigurationPlanificationAvisAlertes(RepertoireLocatairesActifs locataires, EmettreAvisAlertesGestionnaire gestionnaire,
                                                 ProprietesAvisAlertes proprietes) {
        this.avis = new AvisAlertesPlanifiesAdaptateur(locataires,
                locataire -> gestionnaire.traiter(new EmettreAvisAlertesCommande(locataire)));
        this.proprietes = proprietes;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registre) {
        registre.addFixedDelayTask(avis::servir, proprietes.intervalle());
    }
}
