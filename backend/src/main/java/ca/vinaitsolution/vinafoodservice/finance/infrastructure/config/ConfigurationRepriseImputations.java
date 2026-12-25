package ca.vinaitsolution.vinafoodservice.finance.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ConsignerImputationEnEchecGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImputerAchatGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImputerFaitBudgetaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.InscrireEcrituresGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RelancerImputationGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ReprendreImputationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ImputationIsolee;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ImputationsEnEchecLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerImputationsEnEchecGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.transaction.adaptateur.ImputationIsoleeAdaptateur;
import ca.vinaitsolution.vinafoodservice.finance.application.port.DeviseTenuePubliee;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/** Imputation budgétaire des faits et file de reprise des imputations en échec (VF-22, VF-41 ; ADR 0160, 0169). */
@Configuration
public class ConfigurationRepriseImputations {

    @Bean
    ImputerFaitBudgetaireGestionnaire imputerFaitBudgetaireGestionnaire(ImputerAchatGestionnaire achats,
                                                                        InscrireEcrituresGestionnaire ecritures) {
        return new ImputerFaitBudgetaireGestionnaire(achats, ecritures);
    }

    @Bean
    ConsignerImputationEnEchecGestionnaire consignerImputationEnEchecGestionnaire(ImputationsEnEchecRepository file, Horloge horloge,
                                                                                  GenerateurIdentifiant identifiants) {
        return new ConsignerImputationEnEchecGestionnaire(file, horloge, identifiants);
    }

    @Bean
    ImputationIsoleeAdaptateur imputationIsoleeAdaptateur(PlatformTransactionManager transactions,
                                                          ImputerFaitBudgetaireGestionnaire imputation,
                                                          ConsignerImputationEnEchecGestionnaire consignation, DeviseTenuePubliee tenue) {
        return new ImputationIsoleeAdaptateur(transactions, imputation::traiter, consignation::traiter, tenue::devise);
    }

    @Bean
    ReprendreImputationsGestionnaire reprendreImputationsGestionnaire(ImputationsEnEchecRepository file, ImputationIsolee imputation,
                                                                      Horloge horloge) {
        return new ReprendreImputationsGestionnaire(file, imputation, horloge);
    }

    @Bean
    RelancerImputationGestionnaire relancerImputationGestionnaire(ImputationsEnEchecRepository file, Horloge horloge) {
        return new RelancerImputationGestionnaire(file, horloge);
    }

    @Bean
    ListerImputationsEnEchecGestionnaire listerImputationsEnEchecGestionnaire(ImputationsEnEchecLecture lecture) {
        return new ListerImputationsEnEchecGestionnaire(lecture);
    }
}
