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
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsHorsLigne;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireLieuxStockage;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresProductionHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire.PurgerJournalClesGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire.RemplacerParametresSynchronisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.ReglageHorsLigneLecture;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire.LireParametresSynchronisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantCongelationSurplus;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantInscriptionLot;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantProductionRepas;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantSortieCongelation;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantSurplusRepas;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.SourcesRegistresSite;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.ParametresSynchronisationRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

/**
 * Assemblage du module synchronisation (VF-15, VF-40 ; ADR 0153, 0168) : le registre des exécutants associe chaque type de saisie de la tablette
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
    SynchroniserLotGestionnaire synchroniserLotGestionnaire(SourcesPaquetSite sources, SynchroniserLotGestionnaire.Depots depots,
                                                            SynchroniserLotGestionnaire.Services services) {
        SourcesRegistresSite registres = sources.registres();
        return new SynchroniserLotGestionnaire(List.of(new ExecutantConstatReception(sources.receptions()),
                new ExecutantCompteInventaire(sources.comptes()),
                new ExecutantProductionRepas(registres.production()), new ExecutantSurplusRepas(registres.production()),
                new ExecutantCongelationSurplus(registres.congelations()), new ExecutantSortieCongelation(registres.congelations()),
                new ExecutantInscriptionLot(registres.lots())), depots, services);
    }

    @Bean
    SourcesRegistresSite sourcesRegistresSite(RepertoireLieuxStockage lieux, RegistresProductionHorsLigne production,
                                              CongelationsHorsLigne congelations, LotsHorsLigne lots) {
        return new SourcesRegistresSite(lieux, production, congelations, lots);
    }

    @Bean
    LireParametresSynchronisationGestionnaire lireParametresSynchronisationGestionnaire(ReglageHorsLigneLecture reglages) {
        return new LireParametresSynchronisationGestionnaire(reglages);
    }

    @Bean
    RemplacerParametresSynchronisationGestionnaire remplacerParametresSynchronisationGestionnaire(
            ParametresSynchronisationRepository parametres, Horloge horloge) {
        return new RemplacerParametresSynchronisationGestionnaire(parametres, horloge);
    }

    @Bean
    PurgerJournalClesGestionnaire purgerJournalClesGestionnaire(OperationsSynchroniseesRepository journal,
                                                                ParametresSynchronisationLecture parametres, Horloge horloge) {
        return new PurgerJournalClesGestionnaire(journal, parametres, horloge);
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
    SourcesPaquetSite sourcesPaquetSite(RepertoireInstallations installations, ReferencesApprovisionnement references,
                                        SaisiesReceptionInventaire saisies, SourcesRegistresSite registres) {
        return new SourcesPaquetSite(installations, saisies.receptions(), references, saisies.comptes(), registres);
    }

    /** Ports d'écriture publiés de VF-15 (constat de réception, compte d'inventaire), regroupés pour la composition. */
    record SaisiesReceptionInventaire(ReceptionsHorsLigne receptions, ComptesHorsLigne comptes) {
    }

    @Bean
    SaisiesReceptionInventaire saisiesReceptionInventaire(ReceptionsHorsLigne receptions, ComptesHorsLigne comptes) {
        return new SaisiesReceptionInventaire(receptions, comptes);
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
