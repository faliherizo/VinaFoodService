package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReferencesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire.SynchroniserLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.ParametresSynchronisationLecture;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire.LirePaquetSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire.ListerSitesSynchronisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantCompteInventaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantConstatReception;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.SourcesPaquetSite;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.OperationsSynchroniseesRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.transaction.adaptateur.UniteDeTravailSynchronisationAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

/**
 * Assemblage du module synchronisation (VF-15, ADR 0153) : le registre des exécutants associe chaque type de saisie de la tablette
 * à la commande publiée de son module ; un type ajouté s'inscrit ici.
 */
@Configuration
public class ConfigurationSynchronisation {

    @Bean
    UniteDeTravail uniteDeTravailSynchronisation(PlatformTransactionManager transactions) {
        TransactionTemplate transaction = new TransactionTemplate(transactions);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return new UniteDeTravailSynchronisationAdaptateur(transaction);
    }

    @Bean
    SynchroniserLotGestionnaire synchroniserLotGestionnaire(ReceptionsHorsLigne receptions, ComptesHorsLigne comptes,
                                                            SynchroniserLotGestionnaire.Depots depots,
                                                            SynchroniserLotGestionnaire.Services services) {
        return new SynchroniserLotGestionnaire(List.of(new ExecutantConstatReception(receptions), new ExecutantCompteInventaire(comptes)),
                depots, services);
    }

    @Bean
    SynchroniserLotGestionnaire.Depots depotsSynchronisation(OperationsSynchroniseesRepository journal,
                                                             ParametresSynchronisationLecture parametres) {
        return new SynchroniserLotGestionnaire.Depots(journal, parametres);
    }

    @Bean
    SynchroniserLotGestionnaire.Services servicesSynchronisation(UniteDeTravail uniteDeTravailSynchronisation, Horloge horloge,
                                                                 AnnuaireAuteurs annuaire) {
        return new SynchroniserLotGestionnaire.Services(uniteDeTravailSynchronisation, horloge, annuaire);
    }

    @Bean
    SourcesPaquetSite sourcesPaquetSite(RepertoireInstallations installations, ReceptionsHorsLigne receptions,
                                                         ReferencesApprovisionnement references, ComptesHorsLigne comptes) {
        return new SourcesPaquetSite(installations, receptions, references, comptes);
    }

    @Bean
    LirePaquetSiteGestionnaire lirePaquetSiteGestionnaire(SourcesPaquetSite sources, PorteeUtilisateur portee,
                                                          ParametresSynchronisationLecture parametres, Horloge horloge) {
        return new LirePaquetSiteGestionnaire(sources, portee, parametres, horloge);
    }

    @Bean
    ListerSitesSynchronisationGestionnaire listerSitesSynchronisationGestionnaire(RepertoireInstallations installations,
                                                                                PorteeUtilisateur portee) {
        return new ListerSitesSynchronisationGestionnaire(installations, portee);
    }
}
