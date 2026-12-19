package ca.vinaitsolution.vinafoodservice.finance.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.finance.application.commande.ReprendreImputationsCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ReprendreImputationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.planification.adaptateur.RepriseImputationsPlanifieeAdaptateur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.proprietes.ProprietesRepriseImputations;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

/** Passage planifié de la file de reprise des imputations (VF-41) ; coupé par {@code reprise-imputations.active: false}. */
@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("vinafood.finance.reprise-imputations.active")
public class ConfigurationPlanificationReprise implements SchedulingConfigurer {

    private final RepriseImputationsPlanifieeAdaptateur reprise;
    private final ProprietesRepriseImputations proprietes;

    public ConfigurationPlanificationReprise(RepertoireLocatairesActifs locataires, ReprendreImputationsGestionnaire gestionnaire,
                                             ProprietesRepriseImputations proprietes) {
        this.reprise = new RepriseImputationsPlanifieeAdaptateur(locataires,
                locataire -> gestionnaire.traiter(new ReprendreImputationsCommande(locataire)));
        this.proprietes = proprietes;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registre) {
        registre.addFixedDelayTask(reprise::servir, proprietes.intervalle());
    }
}
