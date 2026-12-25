package ca.vinaitsolution.vinafoodservice.menu.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.AppliquerScenarioGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.ClasserMetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.ComposerRepasGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.CreerCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.CreerNouvelleVersionGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.DeciderCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.DeciderRecommandationGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.DefinirRegleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.EnregistrerScenarioGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.PrevoirJourneeExceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.RetirerJourneeExceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.SoumettreCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.AllergenesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ChiffragesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ClassementsLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CompositionsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CycleMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.DecisionsRecommandationLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.HistoriqueMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.JourneesThematiques;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MenusPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PertesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PopularitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PortionsServiesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PresencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReglesLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.RotationsSite;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ScenariosLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesConsultables;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.StocksMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SurplusMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.UniteDeTravailMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.VariantesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.CalendrierCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ComparerScenariosGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ControlerCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.HistoriqueCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.LireCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.LireScenarioGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerCyclesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerDecisionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerJourneesThematiquesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerMetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerReglesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerScenariosGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerStrategiesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.MenuDuJourGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.PopularitesCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ProposerCalageGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.RecommanderGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ReemploisSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ReferencesMenuGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.SimulerGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.CompositionMenuDuJour;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Controles;
import ca.vinaitsolution.vinafoodservice.menu.application.service.PopularitesDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Recommandeur;
import ca.vinaitsolution.vinafoodservice.menu.application.service.ReglesApplicables;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Simulateur;
import ca.vinaitsolution.vinafoodservice.menu.application.service.SourcesRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.application.service.SourcesSimulation;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RegleValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RepasValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RetourValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.VariantesValidation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCalage;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCalageSemaineComplete;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCouvertureTypes;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueEquilibreCout;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueHarmonie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueIngredientsCommuns;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueMetsApprecies;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueNonRedondance;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiquePopulariteMinimale;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueReemploiSurplus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueRepetition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ClassementMetsRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.DecisionRecommandationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.RegleCompositionRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ScenarioSimulationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.ControleCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreRecommandations;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreStrategies;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.SimulateurScenario;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.adaptateur.CycleMenusRepositoryAdaptateur;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.CommentaireCelluleDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.CycleMenusDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.RegleFigeeDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.RepasCycleDepot;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ConfigurationMenu {

    @Bean
    PolitiqueCalage politiqueCalage() {
        return new PolitiqueCalageSemaineComplete();
    }

    @Bean
    CreerCycleGestionnaire.Services servicesCycle(CycleMenusRepository cycles, GenerateurIdentifiant generateur,
                                                 PolitiqueCalage calage) {
        return new CreerCycleGestionnaire.Services(cycles, generateur, calage);
    }

    @Bean
    CreerCycleGestionnaire creerCycleGestionnaire(CreerCycleGestionnaire.Services services, SitesMenu sites, RotationsSite rotations,
                                                  PorteeUtilisateur portee) {
        return new CreerCycleGestionnaire(services, sites, rotations, portee);
    }

    @Bean
    PrevoirJourneeExceptionGestionnaire prevoirJourneeExceptionGestionnaire(CycleMenusRepository cycles,
                                                                            JourneesThematiques journees,
                                                                            PorteeUtilisateur portee) {
        return new PrevoirJourneeExceptionGestionnaire(cycles, journees, portee);
    }

    @Bean
    RetirerJourneeExceptionGestionnaire retirerJourneeExceptionGestionnaire(CycleMenusRepository cycles, PorteeUtilisateur portee) {
        return new RetirerJourneeExceptionGestionnaire(cycles, portee);
    }

    @Bean
    ListerCyclesGestionnaire listerCyclesGestionnaire(CycleMenusLecture lecture, PorteeUtilisateur portee) {
        return new ListerCyclesGestionnaire(lecture, portee);
    }

    @Bean
    LireCycleGestionnaire lireCycleGestionnaire(CycleMenusLecture lecture, MetsMenu mets, PorteeUtilisateur portee,
                                                AnnuaireAuteurs annuaire) {
        return new LireCycleGestionnaire(lecture, mets, portee, annuaire);
    }

    @Bean
    CalendrierCycleGestionnaire calendrierCycleGestionnaire(CycleMenusLecture lecture, RotationsSite rotations,
                                                            PorteeUtilisateur portee) {
        return new CalendrierCycleGestionnaire(lecture, rotations, portee);
    }

    @Bean
    ProposerCalageGestionnaire proposerCalageGestionnaire(SitesMenu sites, RotationsSite rotations, PorteeUtilisateur portee,
                                                          PolitiqueCalage calage) {
        return new ProposerCalageGestionnaire(sites, rotations, portee, calage);
    }

    @Bean
    ListerJourneesThematiquesGestionnaire listerJourneesThematiquesGestionnaire(JourneesThematiques journees) {
        return new ListerJourneesThematiquesGestionnaire(journees);
    }

    /** Stratégies offertes par le logiciel (ADR 0119) : en offrir une nouvelle, c'est ajouter sa politique à cette liste. */
    @Bean
    RegistreStrategies registreStrategiesComposition() {
        return new RegistreStrategies(List.of(new PolitiqueNonRedondance(), new PolitiqueHarmonie(), new PolitiqueEquilibreCout(),
                new PolitiqueRepetition(), new PolitiqueCouvertureTypes(), new PolitiquePopulariteMinimale()));
    }

    @Bean
    ControleCycle controleCycle(RegistreStrategies registre) {
        return new ControleCycle(registre);
    }

    @Bean
    CycleMenusRepositoryAdaptateur.SuiviDepots suiviDepotsCycles(CommentaireCelluleDepot commentaires, RegleFigeeDepot regles) {
        return new CycleMenusRepositoryAdaptateur.SuiviDepots(commentaires, regles);
    }

    @Bean
    CycleMenusRepositoryAdaptateur.Depots depotsCycles(CycleMenusDepot cycles, RepasCycleDepot repas,
                                                       CycleMenusRepositoryAdaptateur.SuiviDepots suivis) {
        return new CycleMenusRepositoryAdaptateur.Depots(cycles, repas, suivis);
    }

    @Bean
    CycleMenusRepositoryAdaptateur.Services servicesCycles(PorteeLocataire portee, GenerateurIdentifiant generateur,
                                                           VerrouTransactionnel verrou) {
        return new CycleMenusRepositoryAdaptateur.Services(portee, generateur, verrou);
    }

    @Bean
    AccesCycle accesCycle(CycleMenusRepository cycles, PorteeUtilisateur portee) {
        return new AccesCycle(cycles, portee);
    }

    @Bean
    AccesLectureCycle accesLectureCycle(CycleMenusLecture lecture, PorteeUtilisateur portee) {
        return new AccesLectureCycle(lecture, portee);
    }

    @Bean
    PopularitesDuCycle popularitesDuCycle(PopularitesMenu popularites) {
        return new PopularitesDuCycle(popularites);
    }

    @Bean
    Controles.Chiffres chiffresControles(CoutsMenu couts, PopularitesDuCycle popularites) {
        return new Controles.Chiffres(couts, popularites);
    }

    @Bean
    ReglesApplicables reglesApplicables(ReglesLecture regles, SitesMenu sites) {
        return new ReglesApplicables(regles, sites);
    }

    @Bean
    Controles controles(ReglesApplicables regles, ClassementsLecture classements, MetsMenu mets, Controles.Chiffres chiffres) {
        return new Controles(regles, classements, mets, chiffres, controleCycle(registreStrategiesComposition()));
    }

    @Bean
    PopularitesCycleGestionnaire popularitesCycleGestionnaire(AccesLectureCycle acces, MetsMenu mets, PopularitesDuCycle popularites,
                                                              Horloge horloge) {
        return new PopularitesCycleGestionnaire(acces, mets, popularites, horloge);
    }

    @Bean
    RepasValidation repasValidation(ReferencesMenu references, MetsMenu mets, VariantesMenu variantes) {
        return new RepasValidation(references, mets, new VariantesValidation(variantes));
    }

    @Bean
    ComposerRepasGestionnaire composerRepasGestionnaire(AccesCycle acces, RepasValidation validation, Horloge horloge) {
        return new ComposerRepasGestionnaire(acces, validation, horloge);
    }

    @Bean
    SoumettreCycleGestionnaire soumettreCycleGestionnaire(AccesCycle acces, Controles controles, Horloge horloge) {
        return new SoumettreCycleGestionnaire(acces, controles, horloge);
    }

    @Bean
    DeciderCycleGestionnaire.Services servicesDecisionCycle(ReglesApplicables regles, ReferencesMenu references, UniteDeTravailMenu unite,
                                                            Horloge horloge) {
        return new DeciderCycleGestionnaire.Services(regles, new RetourValidation(references), unite, horloge);
    }

    @Bean
    DeciderCycleGestionnaire deciderCycleGestionnaire(AccesCycle acces, DeciderCycleGestionnaire.Services services) {
        return new DeciderCycleGestionnaire(acces, services);
    }

    @Bean
    CreerNouvelleVersionGestionnaire creerNouvelleVersionGestionnaire(AccesCycle acces, GenerateurIdentifiant generateur,
                                                                      Horloge horloge) {
        return new CreerNouvelleVersionGestionnaire(acces, new CreerNouvelleVersionGestionnaire.Services(generateur, horloge));
    }

    @Bean
    DefinirRegleGestionnaire.Services servicesRegle(GenerateurIdentifiant generateur, Horloge horloge, PorteeUtilisateur portee) {
        return new DefinirRegleGestionnaire.Services(generateur, horloge, portee);
    }

    @Bean
    DefinirRegleGestionnaire definirRegleGestionnaire(RegleCompositionRepository regles, RegistreStrategies registre,
                                                      ReferencesMenu references, DefinirRegleGestionnaire.Services services) {
        return new DefinirRegleGestionnaire(regles, new RegleValidation(registre, references), services);
    }

    @Bean
    ClasserMetsGestionnaire.Services servicesClassement(PorteeUtilisateur portee, Horloge horloge) {
        return new ClasserMetsGestionnaire.Services(portee, horloge);
    }

    @Bean
    ClasserMetsGestionnaire classerMetsGestionnaire(ClassementMetsRepository classements, MetsMenu mets, ReferencesMenu references,
                                                    ClasserMetsGestionnaire.Services services) {
        return new ClasserMetsGestionnaire(classements, mets, references, services);
    }

    @Bean
    ReferencesMenuGestionnaire referencesMenuGestionnaire(ReferencesMenu references) {
        return new ReferencesMenuGestionnaire(references);
    }

    @Bean
    ListerMetsGestionnaire listerMetsGestionnaire(MetsMenu mets, ClassementsLecture classements) {
        return new ListerMetsGestionnaire(mets, classements);
    }

    @Bean
    ListerStrategiesGestionnaire listerStrategiesGestionnaire(RegistreStrategies registre) {
        return new ListerStrategiesGestionnaire(registre);
    }

    @Bean
    ListerReglesGestionnaire listerReglesGestionnaire(ReglesLecture regles) {
        return new ListerReglesGestionnaire(regles);
    }

    @Bean
    ControlerCycleGestionnaire controlerCycleGestionnaire(AccesLectureCycle acces, Controles controles, Horloge horloge) {
        return new ControlerCycleGestionnaire(acces, controles, horloge);
    }

    @Bean
    HistoriqueCycleGestionnaire historiqueCycleGestionnaire(AccesLectureCycle acces, HistoriqueMenusLecture historique,
                                                            AnnuaireAuteurs annuaire) {
        return new HistoriqueCycleGestionnaire(acces, historique, annuaire);
    }

    /** Stratégies de recommandation offertes par le logiciel (ADR 0143) : en offrir une nouvelle, c'est l'ajouter à cette liste. */
    @Bean
    RegistreRecommandations registreRecommandations() {
        return new RegistreRecommandations(List.of(new PolitiqueIngredientsCommuns(), new PolitiqueMetsApprecies(),
                new PolitiqueReemploiSurplus()));
    }

    @Bean
    SourcesRecommandation.Production productionRecommandationMenu(SurplusMenu surplus, PortionsServiesMenu portions) {
        return new SourcesRecommandation.Production(surplus, portions);
    }

    @Bean
    SourcesRecommandation.Chiffrage chiffrageRecommandation(CoutsMenu couts, PorteeUtilisateur portee) {
        return new SourcesRecommandation.Chiffrage(couts, portee);
    }

    @Bean
    SourcesRecommandation sourcesRecommandation(CompositionsMenu compositions, SourcesRecommandation.Production production,
                                                Controles controles, SourcesRecommandation.Chiffrage chiffrage) {
        return new SourcesRecommandation(compositions, production, controles, chiffrage);
    }

    @Bean
    Recommandeur recommandeur(RegistreRecommandations registre, SourcesRecommandation sources, DecisionsRecommandationLecture decisions) {
        return new Recommandeur(registre, sources, decisions);
    }

    @Bean
    RecommanderGestionnaire recommanderGestionnaire(AccesLectureCycle acces, Recommandeur recommandeur, Horloge horloge) {
        return new RecommanderGestionnaire(acces, recommandeur, horloge);
    }

    @Bean
    ListerDecisionsGestionnaire listerDecisionsGestionnaire(AccesLectureCycle acces, DecisionsRecommandationLecture decisions) {
        return new ListerDecisionsGestionnaire(acces, decisions);
    }

    @Bean
    ReemploisSiteGestionnaire reemploisSiteGestionnaire(AccesLectureCycle acces, Recommandeur recommandeur) {
        return new ReemploisSiteGestionnaire(acces, recommandeur);
    }

    @Bean
    DeciderRecommandationGestionnaire.Services servicesDecisionRecommandation(DecisionRecommandationRepository decisions, UniteDeTravailMenu unite,
                                                               GenerateurIdentifiant generateur, Horloge horloge) {
        return new DeciderRecommandationGestionnaire.Services(decisions, unite, generateur, horloge);
    }

    @Bean
    DeciderRecommandationGestionnaire deciderRecommandationGestionnaire(AccesCycle acces, Recommandeur recommandeur,
                                                                        DeciderRecommandationGestionnaire.Services services) {
        return new DeciderRecommandationGestionnaire(acces, recommandeur, services);
    }

    @Bean
    CompositionMenuDuJour compositionMenuDuJour(MenusPublies menus, MetsMenu mets, AllergenesMenu allergenes, ReferencesMenu references) {
        return new CompositionMenuDuJour(menus, mets, allergenes, references);
    }

    @Bean
    MenuDuJourGestionnaire menuDuJourGestionnaire(SitesConsultables sites, CompositionMenuDuJour composition, PorteeUtilisateur portee,
                                                  Horloge horloge) {
        return new MenuDuJourGestionnaire(sites, composition, portee, horloge);
    }

    @Bean
    SimulateurScenario simulateurScenario() {
        return new SimulateurScenario();
    }

    @Bean
    SourcesSimulation.Previsions previsionsSimulation(PresencesMenu presences, RotationsSite rotations, PopularitesMenu popularites,
                                                      MetsMenu mets) {
        return new SourcesSimulation.Previsions(presences, rotations, popularites, mets);
    }

    @Bean
    SourcesSimulation.Production productionSimulation(StocksMenu stocks, PertesMenu pertes) {
        return new SourcesSimulation.Production(stocks, pertes);
    }

    @Bean
    SourcesSimulation sourcesSimulation(ChiffragesMenu chiffrages, SourcesSimulation.Previsions previsions,
                                        SourcesSimulation.Production production, PorteeUtilisateur portee) {
        return new SourcesSimulation(chiffrages, previsions, production, portee);
    }

    @Bean
    Simulateur simulateur(SourcesSimulation sources, SimulateurScenario calcul, Horloge horloge) {
        return new Simulateur(sources, calcul, horloge);
    }

    @Bean
    SimulerGestionnaire simulerGestionnaire(AccesLectureCycle acces, Simulateur simulateur) {
        return new SimulerGestionnaire(acces, simulateur);
    }

    @Bean
    ListerScenariosGestionnaire listerScenariosGestionnaire(AccesLectureCycle acces, ScenariosLecture scenarios) {
        return new ListerScenariosGestionnaire(acces, scenarios);
    }

    @Bean
    LireScenarioGestionnaire lireScenarioGestionnaire(AccesLectureCycle acces, ScenariosLecture scenarios, Simulateur simulateur) {
        return new LireScenarioGestionnaire(acces, scenarios, simulateur);
    }

    @Bean
    ComparerScenariosGestionnaire comparerScenariosGestionnaire(AccesLectureCycle acces, ScenariosLecture scenarios,
                                                                Simulateur simulateur) {
        return new ComparerScenariosGestionnaire(acces, scenarios, simulateur);
    }

    @Bean
    EnregistrerScenarioGestionnaire enregistrerScenarioGestionnaire(AccesLectureCycle acces, Simulateur simulateur,
                                                                    ScenarioSimulationRepository scenarios,
                                                                    GenerateurIdentifiant generateur) {
        return new EnregistrerScenarioGestionnaire(acces, simulateur, scenarios, generateur);
    }

    @Bean
    AppliquerScenarioGestionnaire.Services servicesApplicationScenario(UniteDeTravailMenu unite, Horloge horloge) {
        return new AppliquerScenarioGestionnaire.Services(unite, horloge);
    }

    @Bean
    AppliquerScenarioGestionnaire appliquerScenarioGestionnaire(AccesCycle acces, ScenarioSimulationRepository scenarios,
                                                                Controles controles, AppliquerScenarioGestionnaire.Services services) {
        return new AppliquerScenarioGestionnaire(acces, scenarios, controles, services);
    }
}
