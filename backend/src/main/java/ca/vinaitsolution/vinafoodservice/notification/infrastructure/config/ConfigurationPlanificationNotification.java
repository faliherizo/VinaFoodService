package ca.vinaitsolution.vinafoodservice.notification.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.ExpedierNotificationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.planification.adaptateur.ExpeditionPlanifieeAdaptateur;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.proprietes.ProprietesNotification;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Expédition planifiée des notifications à la cadence {@code vinafood.notification.intervalle} ; coupée par {@code expedition-active: false}. */
@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("vinafood.notification.expedition-active")
public class ConfigurationPlanificationNotification implements SchedulingConfigurer {

    private final ExpeditionPlanifieeAdaptateur expedition;
    private final ProprietesNotification proprietes;

    public ConfigurationPlanificationNotification(RepertoireLocatairesActifs locataires, ExpedierNotificationsGestionnaire expedition,
                                                  PlatformTransactionManager transactions, ProprietesNotification proprietes) {
        this.expedition = new ExpeditionPlanifieeAdaptateur(locataires, expedition, new TransactionTemplate(transactions));
        this.proprietes = proprietes;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registre) {
        registre.addFixedDelayTask(expedition::expedier, proprietes.intervalle());
    }

    @Bean
    public ExpeditionPlanifieeAdaptateur expeditionPlanifiee() {
        return expedition;
    }
}
