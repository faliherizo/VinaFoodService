package ca.vinaitsolution.vinafoodservice.finance.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PartBudgetUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ApprouverBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImputerAchatGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.InscrireEcrituresGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RemplacerParametresBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ReviserBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirDeboursGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirPrevisionnelGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.AchatsFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CoutsRecettesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.EcrituresLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.FraicheurComptableFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.MenusFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrestatairesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PresencesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ConsulterConsommationGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerBudgetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerEcrituresGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.PrevisionnelHebdomadaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ReferencesBudgetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.service.AccesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ContexteBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.DeviseTenue;
import ca.vinaitsolution.vinafoodservice.finance.application.service.LecturesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SourcesPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SitesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresBudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PrevisionnelRepository;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur.BudgetsLectureAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemblage des budgets, du journal des écritures et du prévisionnel hebdomadaire (VF-22 ; ADR 0159, 0160). */
@Configuration
public class ConfigurationBudgets {

    /** Horloge et identifiants injectés (ADR 0002), partagés par les gestionnaires des budgets. */
    record ServicesBudgets(PorteeBudgets portee, Horloge horloge, GenerateurIdentifiant identifiants, DeviseTenue tenue) {
    }

    @Bean
    PorteeBudgets porteeBudgets(PorteeUtilisateur portee, PartBudgetUtilisateur parts) {
        return new PorteeBudgets(portee, parts);
    }

    @Bean
    ServicesBudgets servicesBudgets(PorteeBudgets portee, Horloge horloge, GenerateurIdentifiant identifiants, DeviseTenue tenue) {
        return new ServicesBudgets(portee, horloge, identifiants, tenue);
    }

    @Bean
    AccesBudgets accesBudgets(BudgetRepository budgets, PorteeBudgets portee) {
        return new AccesBudgets(budgets, portee);
    }

    @Bean
    SitesBudgets sitesBudgets(SitesFinance sites, PrestatairesFinance prestataires) {
        return new SitesBudgets(sites, prestataires);
    }

    @Bean
    BudgetsLectureAdaptateur.Registres registresLectureBudgets(BudgetRepository budgets, ParametresBudgetRepository parametres) {
        return new BudgetsLectureAdaptateur.Registres(budgets, parametres);
    }

    @Bean
    SaisirBudgetGestionnaire saisirBudgetGestionnaire(BudgetRepository budgets, SitesBudgets sources, BudgetsLecture lecture,
                                                      ServicesBudgets services) {
        return new SaisirBudgetGestionnaire(budgets, new SaisirBudgetGestionnaire.Sources(sources.sites(), sources.prestataires(), lecture),
                new SaisirBudgetGestionnaire.Services(services.portee(), services.horloge(), services.identifiants(),
                services.tenue()));
    }

    @Bean
    ReviserBudgetGestionnaire reviserBudgetGestionnaire(AccesBudgets acces, Horloge horloge) {
        return new ReviserBudgetGestionnaire(acces, horloge);
    }

    @Bean
    ApprouverBudgetGestionnaire approuverBudgetGestionnaire(AccesBudgets acces, Horloge horloge) {
        return new ApprouverBudgetGestionnaire(acces, horloge);
    }

    @Bean
    SaisirDeboursGestionnaire saisirDeboursGestionnaire(JournalRepository journal, ServicesBudgets services, UniteDeTravailFinance unite) {
        return new SaisirDeboursGestionnaire(journal, new SaisirDeboursGestionnaire.Services(services.portee(), services.horloge(),
                services.identifiants(), unite));
    }

    @Bean
    SaisirPrevisionnelGestionnaire saisirPrevisionnelGestionnaire(PrevisionnelRepository previsionnels, SitesBudgets sites,
                                                                  ServicesBudgets services) {
        return new SaisirPrevisionnelGestionnaire(previsionnels, sites,
                new SaisirPrevisionnelGestionnaire.Services(services.portee(), services.horloge()));
    }

    @Bean
    RemplacerParametresBudgetGestionnaire remplacerParametresBudgetGestionnaire(ParametresBudgetRepository parametres, Horloge horloge) {
        return new RemplacerParametresBudgetGestionnaire(parametres, horloge);
    }

    @Bean
    ImputerAchatGestionnaire imputerAchatGestionnaire(JournalRepository journal, AchatsFinance achats, UniteDeTravailFinance unite,
                                                      ServicesBudgets services) {
        return new ImputerAchatGestionnaire(journal, achats, new ImputerAchatGestionnaire.Services(unite, services.horloge(),
                services.identifiants(), services.tenue()));
    }

    @Bean
    InscrireEcrituresGestionnaire inscrireEcrituresGestionnaire(JournalRepository journal, ServicesBudgets services) {
        return new InscrireEcrituresGestionnaire(journal, services.horloge(), services.identifiants(), services.tenue());
    }

    @Bean
    LecturesBudgets lecturesBudgets(BudgetsLecture budgets, EcrituresLecture ecritures, FraicheurComptableFinance comptables) {
        return new LecturesBudgets(budgets, ecritures, comptables);
    }

    @Bean
    ReferencesBudgetsGestionnaire referencesBudgetsGestionnaire(SitesBudgets sites, LecturesBudgets lectures, ServicesBudgets services) {
        return new ReferencesBudgetsGestionnaire(sites, lectures, contexte(services));
    }

    @Bean
    ConsulterConsommationGestionnaire consulterConsommationGestionnaire(SitesBudgets sites, LecturesBudgets lectures,
                                                                        ServicesBudgets services) {
        return new ConsulterConsommationGestionnaire(sites, lectures, contexte(services));
    }

    @Bean
    SourcesPrevisionnel sourcesPrevisionnelHebdomadaire(PresencesFinance presences, MenusFinance menus, CoutsRecettesFinance couts) {
        return new SourcesPrevisionnel(presences, menus, couts);
    }

    @Bean
    PrevisionnelHebdomadaireGestionnaire previsionnelHebdomadaireGestionnaire(SourcesPrevisionnel sources,
                                                                              SitesBudgets sites, LecturesBudgets lectures,
                                                                              ServicesBudgets services) {
        return new PrevisionnelHebdomadaireGestionnaire(sources, sites, lectures, contexte(services));
    }

    @Bean
    ListerBudgetsGestionnaire listerBudgetsGestionnaire(BudgetsLecture lecture, SitesBudgets sites, PorteeBudgets portee) {
        return new ListerBudgetsGestionnaire(lecture, sites, portee);
    }

    @Bean
    LireBudgetGestionnaire lireBudgetGestionnaire(BudgetsLecture lecture, SitesBudgets sites, PorteeBudgets portee) {
        return new LireBudgetGestionnaire(lecture, sites, portee);
    }

    @Bean
    ListerEcrituresGestionnaire listerEcrituresGestionnaire(EcrituresLecture lecture, SitesBudgets sites, ServicesBudgets services) {
        return new ListerEcrituresGestionnaire(lecture, sites, contexte(services));
    }

    private static ContexteBudgets contexte(ServicesBudgets services) {
        return new ContexteBudgets(services.portee(), services.horloge(), services.tenue());
    }
}
