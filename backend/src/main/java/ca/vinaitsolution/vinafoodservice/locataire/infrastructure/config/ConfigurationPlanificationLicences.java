package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ReleverLicencesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.planification.adaptateur.ReleveLicencesPlanifieAdaptateur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.proprietes.ProprietesLicences;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Relevé planifié des licences à la cadence {@code vinafood.licences.intervalle} ; coupé par {@code releve-actif: false}. */
@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("vinafood.licences.releve-actif")
public class ConfigurationPlanificationLicences implements SchedulingConfigurer {

    private final ReleveLicencesPlanifieAdaptateur releve;
    private final ProprietesLicences proprietes;

    public ConfigurationPlanificationLicences(RepertoireLocatairesActifs locataires, ReleverLicencesGestionnaire releve,
                                              PlatformTransactionManager transactions, ProprietesLicences proprietes) {
        this.releve = new ReleveLicencesPlanifieAdaptateur(locataires, releve, new TransactionTemplate(transactions));
        this.proprietes = proprietes;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registre) {
        registre.addFixedDelayTask(releve::relever, proprietes.intervalle());
    }

    @Bean
    public ReleveLicencesPlanifieAdaptateur releveLicencesPlanifie() {
        return releve;
    }
}
