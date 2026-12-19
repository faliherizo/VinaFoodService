package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.CreerContingentGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.DeclarerFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.DefinirCeduleGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.EnregistrerPresenceReelleGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.RemplacerParametresPrevisionGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.RetirerFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.CedulesSite;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.ContingentLecture;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SitesConnus;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SitesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.LireParametresPrevisionGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.ListerContingentsGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.ListerFacteursGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.ListerTypesPrevisionGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.PrevoirPresencesGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.EnvironnementPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SiteLisible;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SourcesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.VerificationsPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevisionContingents;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevisionCorrectionEcarts;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.CeduleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ContingentRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.FacteurRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPrevisionRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.PresenceReelleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.RemplacerParametresPopulariteGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PortionsServies;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesMets;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.EstimerPopulariteGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.LireParametresPopulariteGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.EstimationsPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SourcesPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePopulariteObservee;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPopulariteRepository;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.RemplacerParametresQuantitesGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsConnus;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsOfferts;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SurplusUtilisables;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.LireParametresQuantitesGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.RecommanderQuantitesGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.EnvironnementQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.PrevisionSite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.RecommandationQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SourcesQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiqueQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiqueQuantitesConsommationObservee;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiqueQuantitesPartsPrevues;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresQuantitesRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ConfigurationPrevision {

    /** Données exclues des calculs, publiées par le pilotage (VF-39) : lues par la prévision, la popularité et les quantités. */
    private final DonneesExclues exclusions;

    public ConfigurationPrevision(DonneesExclues exclusions) {
        this.exclusions = exclusions;
    }

    @Bean
    CreerContingentGestionnaire creerContingentGestionnaire(ContingentRepository contingents, GenerateurIdentifiant generateur) {
        return new CreerContingentGestionnaire(contingents, generateur);
    }

    @Bean
    DefinirCeduleGestionnaire.Depots depotsCedule(ContingentRepository contingents, CeduleRepository cedules) {
        return new DefinirCeduleGestionnaire.Depots(contingents, cedules);
    }

    @Bean
    DefinirCeduleGestionnaire definirCeduleGestionnaire(DefinirCeduleGestionnaire.Depots depots, SitesPrevision sites,
                                                        PorteeUtilisateur portee, GenerateurIdentifiant generateur) {
        return new DefinirCeduleGestionnaire(depots, sites, portee, generateur);
    }

    @Bean
    ListerContingentsGestionnaire listerContingentsGestionnaire(ContingentLecture lecture, PorteeUtilisateur portee) {
        return new ListerContingentsGestionnaire(lecture, portee);
    }

    @Bean
    PolitiquePrevisionContingents strategieContingents() {
        return new PolitiquePrevisionContingents();
    }

    @Bean
    PolitiquePrevisionCorrectionEcarts strategieCorrectionEcarts() {
        return new PolitiquePrevisionCorrectionEcarts();
    }

    /** Toutes les stratégies déclarées comme beans : une nouvelle stratégie s'ajoute sans modifier ce registre (ADR 0104). */
    @Bean
    PolitiquesPrevision registreStrategies(List<PolitiquePrevision> strategies) {
        return new PolitiquesPrevision(strategies);
    }

    @Bean
    VerificationsPrevision verificationsPrevision(SitesPrevision sites, TypesPrevision types, PorteeUtilisateur portee) {
        return new VerificationsPrevision(sites, types, portee);
    }

    @Bean
    EnregistrerPresenceReelleGestionnaire enregistrerPresenceReelleGestionnaire(PresenceReelleRepository presences,
                                                                                VerificationsPrevision verifications, Horloge horloge,
                                                                                GenerateurIdentifiant generateur) {
        return new EnregistrerPresenceReelleGestionnaire(presences, verifications, horloge, generateur);
    }

    @Bean
    DeclarerFacteurGestionnaire declarerFacteurGestionnaire(FacteurRepository facteurs, VerificationsPrevision verifications,
                                                            GenerateurIdentifiant generateur) {
        return new DeclarerFacteurGestionnaire(facteurs, verifications, generateur);
    }

    @Bean
    RetirerFacteurGestionnaire retirerFacteurGestionnaire(FacteurRepository facteurs, PorteeUtilisateur portee) {
        return new RetirerFacteurGestionnaire(facteurs, portee);
    }

    @Bean
    RemplacerParametresPrevisionGestionnaire remplacerParametresPrevisionGestionnaire(ParametresPrevisionRepository parametres,
                                                                                      Horloge horloge) {
        return new RemplacerParametresPrevisionGestionnaire(parametres, horloge);
    }

    @Bean
    LireParametresPrevisionGestionnaire lireParametresPrevisionGestionnaire(ParametresPrevisionRepository parametres) {
        return new LireParametresPrevisionGestionnaire(parametres);
    }

    @Bean
    ListerTypesPrevisionGestionnaire listerTypesPrevisionGestionnaire(TypesPrevision types) {
        return new ListerTypesPrevisionGestionnaire(types);
    }

    @Bean
    ListerFacteursGestionnaire listerFacteursGestionnaire(FacteurRepository facteurs, SiteLisible site) {
        return new ListerFacteursGestionnaire(facteurs, site);
    }

    @Bean
    SiteLisible siteLisible(PorteeUtilisateur portee, SitesConnus sites) {
        return new SiteLisible(portee, sites);
    }

    @Bean
    SourcesPrevision sourcesPrevision(CedulesSite cedules, PresenceReelleRepository presences,
                                                         FacteurRepository facteurs, ParametresPrevisionRepository parametres) {
        return new SourcesPrevision(cedules, presences, facteurs, parametres, exclusions);
    }

    @Bean
    EnvironnementPrevision environnementPrevision(SiteLisible site, Horloge horloge) {
        return new EnvironnementPrevision(site, horloge);
    }

    @Bean
    PrevoirPresencesGestionnaire prevoirPresencesGestionnaire(SourcesPrevision sources, TypesPrevision types,
                                                              PolitiquesPrevision strategies,
                                                              EnvironnementPrevision environnement) {
        return new PrevoirPresencesGestionnaire(sources, types, strategies, environnement);
    }

    @Bean
    PolitiquePopulariteObservee strategiePartsObservees() {
        return new PolitiquePopulariteObservee();
    }

    /** Toutes les stratégies de popularité déclarées comme beans (ADR 0104, 0126). */
    @Bean
    PolitiquesPopularite registreStrategiesPopularite(List<PolitiquePopularite> strategies) {
        return new PolitiquesPopularite(strategies);
    }

    @Bean
    SourcesPopularite sourcesPopularite(PortionsServies portions, TypesMets types, CedulesSite cedules,
                                        ParametresPopulariteRepository parametres) {
        return new SourcesPopularite(portions, types, cedules, parametres, exclusions);
    }

    @Bean
    EstimationsPopularite estimationsPopularite(SourcesPopularite sources, PolitiquesPopularite strategies, Horloge horloge) {
        return new EstimationsPopularite(sources, strategies, horloge);
    }

    @Bean
    EstimerPopulariteGestionnaire estimerPopulariteGestionnaire(EstimationsPopularite estimations, TypesPrevision types,
                                                                SiteLisible site) {
        return new EstimerPopulariteGestionnaire(estimations, types, site);
    }

    @Bean
    LireParametresPopulariteGestionnaire lireParametresPopulariteGestionnaire(ParametresPopulariteRepository parametres) {
        return new LireParametresPopulariteGestionnaire(parametres);
    }

    @Bean
    RemplacerParametresPopulariteGestionnaire remplacerParametresPopulariteGestionnaire(ParametresPopulariteRepository parametres,
                                                                                        Horloge horloge) {
        return new RemplacerParametresPopulariteGestionnaire(parametres, horloge);
    }

    @Bean
    PolitiqueQuantitesPartsPrevues strategiePartsPrevues() {
        return new PolitiqueQuantitesPartsPrevues();
    }

    @Bean
    PolitiqueQuantitesConsommationObservee strategieConsommationObservee() {
        return new PolitiqueQuantitesConsommationObservee();
    }

    /** Toutes les stratégies de quantités déclarées comme beans (ADR 0104, 0138). */
    @Bean
    PolitiquesQuantites registreStrategiesQuantites(List<PolitiqueQuantites> strategies) {
        return new PolitiquesQuantites(strategies);
    }

    @Bean
    SourcesQuantites sourcesQuantites(MetsOfferts menus, MetsConnus mets, SurplusUtilisables surplus,
                                      ParametresQuantitesRepository parametres) {
        return new SourcesQuantites(menus, mets, surplus, parametres);
    }

    @Bean
    EnvironnementQuantites environnementQuantites(PolitiquesQuantites strategies, PrevisionsDesQuantites previsions) {
        return new EnvironnementQuantites(strategies, previsions.site(), previsions.reelles());
    }

    /** Prévision des présences (VF-16) lue par les quantités, et les présences réelles qu'elles observent. */
    record PrevisionsDesQuantites(PrevisionSite site, PresenceReelleRepository reelles) {
    }

    @Bean
    PrevisionsDesQuantites previsionsDesQuantites(SourcesPrevision sources, TypesPrevision types, PolitiquesPrevision strategies,
                                                  EnvironnementPrevision environnement) {
        return new PrevisionsDesQuantites(new PrevisionSite(sources, types, strategies, environnement.horloge()), sources.presences());
    }

    @Bean
    RecommandationQuantites recommandationQuantites(SourcesQuantites sources, EstimationsPopularite popularite,
                                                    EnvironnementQuantites environnement) {
        return new RecommandationQuantites(sources, popularite, environnement);
    }

    @Bean
    RecommanderQuantitesGestionnaire recommanderQuantitesGestionnaire(RecommandationQuantites recommandation, SiteLisible site) {
        return new RecommanderQuantitesGestionnaire(recommandation, site);
    }

    @Bean
    LireParametresQuantitesGestionnaire lireParametresQuantitesGestionnaire(ParametresQuantitesRepository parametres) {
        return new LireParametresQuantitesGestionnaire(parametres);
    }

    @Bean
    RemplacerParametresQuantitesGestionnaire remplacerParametresQuantitesGestionnaire(ParametresQuantitesRepository parametres,
                                                                                      Horloge horloge) {
        return new RemplacerParametresQuantitesGestionnaire(parametres, horloge);
    }
}
