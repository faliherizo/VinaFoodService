package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.AccuserAlerteGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.RemplacerParametresAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AccusesAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BudgetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DenreesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.InventaireAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SurplusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.UnitesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.AlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireParametresAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.RechercherDenreesAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.LecturesAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ReferencesAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceBudgets;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceCongelations;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceEcartsInventaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceLotsPerimes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceLotsPrioritaires;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourcePertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceStocksCritiques;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceSurplus;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AccusesAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.adaptateur.ParametresAlertesRepositoryAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.NiveauxCritiquesDepot;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.ParametresAlertesDepot;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.ReglagesAlertesDepot;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;

/**
 * Assemblage des alertes métier (VF-14, EF-47, ADR 0149) : le registre des sources associe chaque type d'alerte du logiciel à ses
 * calculs, chacun lisant le port publié d'un module ; un type ajouté au logiciel s'inscrit ici avec ses sources.
 */
@Configuration
public class ConfigurationAlertes {

    /** Horloge de la plateforme : son fuseau date les instants publiés en facteurs (ADR 0198). */
    private final Clock clock;

    public ConfigurationAlertes(Clock clock) {
        this.clock = clock;
    }

    /** Ports des contrôles qui ne relèvent pas des stocks : anomalies des registres (VF-39) et consommation des budgets (VF-41). */
    record PortsControles(CalculAnomalies anomalies, BudgetsPilotage budgets) {
    }

    @Bean
    PortsControles portsControlesAlertes(CalculAnomalies anomalies, BudgetsPilotage budgets) {
        return new PortsControles(anomalies, budgets);
    }

    /** Registre des sources d'alertes (ADR 0149), dans l'ordre du catalogue des types. */
    @Bean
    List<SourceAlertes> sourcesAlertes(InventaireAlertesPilotage inventaire, SurplusPilotage surplus, ProductionPilotage production,
                                       PortsControles controles) {
        return List.of(new SourceLotsPrioritaires(inventaire), new SourceLotsPerimes(inventaire), new SourceCongelations(inventaire),
                new SourceSurplus(surplus), new SourceStocksCritiques(inventaire), new SourceEcartsInventaire(inventaire, clock.getZone()),
                new SourcePertes(production), new SourceAnomalies(controles.anomalies()), new SourceBudgets(controles.budgets()));
    }

    @Bean
    LecturesAlertes lecturesAlertes(SitesPilotage sites, ParametresAlertesRepository parametres, UnitesPilotage unites,
                                    AccusesAlertesLecture accuses) {
        return new LecturesAlertes(sites, parametres, unites, accuses);
    }

    @Bean
    CalculAlertes calculAlertes(LecturesAlertes lectures, PorteeUtilisateur portee, List<SourceAlertes> sourcesAlertes, Horloge horloge) {
        return new CalculAlertes(lectures, portee, sourcesAlertes, horloge);
    }

    @Bean
    AlertesGestionnaire alertesGestionnaire(CalculAlertes calcul, LectureUniquePilotage lecture) {
        return new AlertesGestionnaire(calcul, lecture);
    }

    @Bean
    AccuserAlerteGestionnaire accuserAlerteGestionnaire(CalculAlertes calcul, AccusesAlertesRepository accuses,
                                                        GenerateurIdentifiant identifiants, Horloge horloge) {
        return new AccuserAlerteGestionnaire(calcul, accuses, identifiants, horloge);
    }

    @Bean
    ReferencesAlertes referencesAlertes(DenreesPilotage denrees, SitesPilotage sites) {
        return new ReferencesAlertes(denrees, sites);
    }

    @Bean
    LireParametresAlertesGestionnaire lireParametresAlertesGestionnaire(ParametresAlertesRepository parametres, DenreesPilotage denrees) {
        return new LireParametresAlertesGestionnaire(parametres, denrees);
    }

    @Bean
    RechercherDenreesAlertesGestionnaire rechercherDenreesAlertesGestionnaire(DenreesPilotage denrees) {
        return new RechercherDenreesAlertesGestionnaire(denrees);
    }

    @Bean
    RemplacerParametresAlertesGestionnaire remplacerParametresAlertesGestionnaire(ParametresAlertesRepository parametres,
                                                                                  ReferencesAlertes references, PorteeUtilisateur portee,
                                                                                  Horloge horloge) {
        return new RemplacerParametresAlertesGestionnaire(parametres, references, portee, horloge);
    }

    @Bean
    ParametresAlertesRepositoryAdaptateur.Depots depotsParametresAlertes(ParametresAlertesDepot parametres,
                                                                         ReglagesAlertesDepot reglages, NiveauxCritiquesDepot niveaux) {
        return new ParametresAlertesRepositoryAdaptateur.Depots(parametres, reglages, niveaux);
    }
}
