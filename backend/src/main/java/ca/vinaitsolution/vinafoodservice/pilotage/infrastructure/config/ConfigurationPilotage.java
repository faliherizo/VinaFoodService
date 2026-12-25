package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PartBudgetUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AchatsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BudgetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CommandesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CompositionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ClassementsPertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CoutsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CyclesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DevisePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FamillesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FournisseursPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.InventairePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesConvivesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrestatairesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.RenduRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TypesRepasPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ValorisationInventairePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.EvolutionCoutsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.ExporterRapportGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.RapportCoutsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.ReferencesPilotageGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.TableauDeBordGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.AssemblageRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.BornesJournee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAchats;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculCoutConvive;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculFaits;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculValeurInventaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DecoupagePrestataires;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.LecturesTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.PorteePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.PorteeTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceAlertesIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceBudgetIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceCommandes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceCouts;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceDecompte;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceDenreesASurveiller;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceValeurInventaire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.IndicateurPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.Map;

/**
 * Assemblage du module pilotage (VF-24, VF-25, VF-14, VF-52) : rapports et tableaux de bord composés à la lecture à partir des ports publiés des
 * autres modules ; le registre des sources d'indicateurs associe chaque indicateur du logiciel à son calcul.
 */
@Configuration
public class ConfigurationPilotage {

    @Bean
    PorteePilotage porteePilotage(PorteeUtilisateur portee, SitesPilotage sites) {
        return new PorteePilotage(portee, sites);
    }

    /** Registre des rapports comptables (VF-51, ADR 0179) : chaque type de rapport et son calcul. */
    record RapportsComptables(Map<TypeRapport, CalculFaits> calculs) {
    }

    /** Un rapport comptable ajouté au logiciel s'inscrit ici avec son calcul (ADR 0179). */
    @Bean
    RapportsComptables rapportsComptables(AchatsPilotage achats, ValorisationInventairePilotage valorisation,
                                          PresencesConvivesPilotage presences, Clock clock) {
        BornesJournee journees = new BornesJournee(clock.getZone());
        return new RapportsComptables(Map.of(
                TypeRapport.ACHATS, new CalculAchats(achats),
                TypeRapport.VALEUR_INVENTAIRE, new CalculValeurInventaire(valorisation, journees),
                TypeRapport.COUT_CONVIVE, new CalculCoutConvive(new CalculCoutConvive.Sources(valorisation, presences), journees)));
    }

    /** Sources des faits de la production : portions servies et pertes, coûts de revient, repas exclus des calculs. */
    record SourcesFaits(ProductionPilotage production, CoutsPilotage couts, DonneesExclues exclusions) {
    }

    @Bean
    SourcesFaits sourcesFaits(ProductionPilotage production, CoutsPilotage couts, DonneesExclues exclusions) {
        return new SourcesFaits(production, couts, exclusions);
    }

    /** Découpage des faits en tranches de prestataire, selon la part résolue côté serveur (VF-98, ADR 0207). */
    @Bean
    DecoupagePrestataires decoupagePrestataires(PrestatairesPilotage prestataires, PartBudgetUtilisateur parts) {
        return new DecoupagePrestataires(prestataires, parts);
    }

    @Bean
    CalculRapport calculRapport(SourcesFaits sources, RapportsComptables comptables, DecoupagePrestataires decoupage) {
        return new CalculRapport(sources.production(), sources.couts(), sources.exclusions(), comptables.calculs(), decoupage);
    }

    @Bean
    AssemblageRapport.Sources sourcesPilotage(TypesRepasPilotage typesRepas, FournisseursPilotage fournisseurs,
                                              FamillesPilotage familles, ClassementsPertesPilotage classements) {
        return new AssemblageRapport.Sources(typesRepas, fournisseurs, familles, classements);
    }

    @Bean
    AssemblageRapport assemblageRapport(PorteePilotage portee, CalculRapport calcul, AssemblageRapport.Sources sources, Horloge horloge) {
        return new AssemblageRapport(portee, calcul, sources, horloge);
    }

    @Bean
    ReferencesPilotageGestionnaire referencesPilotageGestionnaire(PorteePilotage portee) {
        return new ReferencesPilotageGestionnaire(portee);
    }

    @Bean
    RapportCoutsGestionnaire rapportCoutsGestionnaire(AssemblageRapport assemblage, LectureUniquePilotage lecture) {
        return new RapportCoutsGestionnaire(assemblage, lecture);
    }

    @Bean
    ExporterRapportGestionnaire exporterRapportGestionnaire(AssemblageRapport assemblage, RenduRapport rendu,
                                                            LectureUniquePilotage lecture) {
        return new ExporterRapportGestionnaire(assemblage, rendu, lecture);
    }

    @Bean
    EvolutionCoutsGestionnaire evolutionCoutsGestionnaire(PorteePilotage portee, CalculRapport calcul, Horloge horloge,
                                                          LectureUniquePilotage lecture) {
        return new EvolutionCoutsGestionnaire(portee, calcul, horloge, lecture);
    }

    /** Sources de lecture des indicateurs, par module publiant. */
    record SourcesTableau(InventairePilotage inventaire, CommandesPilotage commandes, CyclesPilotage cycles,
                          PresencesPilotage presences) {
    }

    @Bean
    SourcesTableau sourcesTableau(InventairePilotage inventaire, CommandesPilotage commandes, CyclesPilotage cycles,
                                  PresencesPilotage presences) {
        return new SourcesTableau(inventaire, commandes, cycles, presences);
    }

    @Bean
    TableauDeBordGestionnaire tableauDeBordGestionnaire(LecturesTableau lectures, PorteeUtilisateur portee,
                                                        Map<IndicateurPilotage, SourceIndicateur> sources, Horloge horloge) {
        return new TableauDeBordGestionnaire(lectures, new PorteeTableau(portee), sources, horloge);
    }

    @Bean
    LecturesTableau lecturesTableau(SitesPilotage sites, CompositionPilotage composition, LectureUniquePilotage lecture) {
        return new LecturesTableau(sites, composition, lecture);
    }

    @Bean
    SourceBudgetIndicateur sourceBudgetIndicateur(BudgetsPilotage budgets, DevisePilotage devise) {
        return new SourceBudgetIndicateur(budgets, devise);
    }

    /** Registre des indicateurs (ADR 0141) : un indicateur ajouté au logiciel s'inscrit ici avec sa source. */
    @Bean
    Map<IndicateurPilotage, SourceIndicateur> sourcesIndicateurs(CalculRapport calcul, SourcesTableau sources, CalculAlertes alertes,
                                                                 SourceBudgetIndicateur budget) {
        return Map.of(IndicateurPilotage.COUTS_SERVIS, new SourceCouts(calcul, TypeRapport.SERVI),
                IndicateurPilotage.PERTES, new SourceCouts(calcul, TypeRapport.PERTES),
                IndicateurPilotage.PRESENCES_PREVUES, SourceDecompte.presencesDuJour(sources.presences()),
                IndicateurPilotage.COMMANDES_A_VALIDER, SourceCommandes.aValider(sources.commandes()),
                IndicateurPilotage.COMMANDES_ENVOYEES, SourceCommandes.envoyees(sources.commandes()),
                IndicateurPilotage.VALEUR_INVENTAIRE, new SourceValeurInventaire(sources.inventaire()),
                IndicateurPilotage.DENREES_A_SURVEILLER, new SourceDenreesASurveiller(sources.inventaire()),
                IndicateurPilotage.CYCLES_EN_VALIDATION, SourceDecompte.cyclesEnValidation(sources.cycles()),
                IndicateurPilotage.ALERTES, new SourceAlertesIndicateur(alertes),
                IndicateurPilotage.BUDGET, budget);
    }
}
