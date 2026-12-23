package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesActeurs;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.RemplacerParametresAnomaliesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.TraiterAnomalieGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ArticlesRecusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrixFacturesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BilansMetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DenreesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PertesStockPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PortionsServiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesReellesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.RenduAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TraitementsAnomaliesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TypesRepasPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.AnomaliesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.ExporterAnomaliesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireParametresAnomaliesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.AuteursAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurModificationsApresCloture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurCorrectionsRepetees;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurModificationsTardives;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurPortionsHorsNorme;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurPresencesHorsNorme;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurSaisiesIncoherentes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.FiltrageAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourcesControles;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.HorodatageTraitement;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.LecturesAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ObjetsSaisis;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.TempsDetection;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.TraitementsAnomaliesRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

/**
 * Assemblage de la détection des anomalies de saisie (VF-31, EF-63, ADR 0155) : le registre des détecteurs associe chaque type
 * d'anomalie à ses calculs, chacun lisant le port publié d'un module ; un détecteur ajouté au logiciel s'inscrit ici, sans
 * modifier le calcul.
 */
@Configuration
public class ConfigurationAnomalies {

    @Bean
    ObjetsSaisis objetsSaisis(TypesRepasPilotage typesRepas) {
        return new ObjetsSaisis(typesRepas);
    }

    @Bean
    AuteursAnomalies auteursAnomalies(RolesActeurs roles) {
        return new AuteursAnomalies(roles);
    }

    /** Registre des détecteurs d'anomalies (ADR 0155), dans l'ordre du catalogue des types. */
    @Bean
    List<DetecteurAnomalies> detecteursAnomalies(SaisiesPilotage saisies, DetecteurSaisiesIncoherentes.Sources sources,
                                                 AuteursAnomalies auteurs, SourcesControles controles) {
        List<DetecteurAnomalies> detecteurs = new ArrayList<>(List.of(new DetecteurCorrectionsRepetees(saisies, auteurs),
                new DetecteurPresencesHorsNorme(sources.presences()), new DetecteurPortionsHorsNorme(sources.portions()),
                new DetecteurSaisiesIncoherentes(sources), new DetecteurModificationsTardives(saisies, auteurs)));
        detecteurs.addAll(controles.detecteurs());
        detecteurs.add(new DetecteurModificationsApresCloture(saisies, auteurs));
        return List.copyOf(detecteurs);
    }

    @Bean
    SourcesControles sourcesControles(BilansMetsPilotage bilans, PertesStockPilotage pertes, DenreesPilotage denrees,
                                      SourcesControles.Achats achats) {
        return new SourcesControles(bilans, pertes, denrees, achats);
    }

    @Bean
    SourcesControles.Achats achatsControles(ArticlesRecusPilotage articles, PrixFacturesPilotage factures) {
        return new SourcesControles.Achats(articles, factures);
    }

    @Bean
    DetecteurSaisiesIncoherentes.Sources sourcesSaisiesIncoherentes(PresencesReellesPilotage presences, PortionsServiesPilotage portions) {
        return new DetecteurSaisiesIncoherentes.Sources(presences, portions);
    }

    @Bean
    LecturesAnomalies lecturesAnomalies(SitesPilotage sites, ParametresAnomaliesRepository parametres,
                                        TraitementsAnomaliesLecture traitements, ObjetsSaisis objets) {
        return new LecturesAnomalies(sites, parametres, traitements, objets);
    }

    @Bean
    TempsDetection tempsDetection(Horloge horloge, Clock clock) {
        return new TempsDetection(horloge, clock.getZone());
    }

    @Bean
    CalculAnomalies calculAnomalies(LecturesAnomalies lectures, PorteeUtilisateur portee, List<DetecteurAnomalies> detecteursAnomalies,
                                    TempsDetection temps) {
        return new CalculAnomalies(lectures, portee, detecteursAnomalies, temps);
    }

    @Bean
    FiltrageAnomalies filtrageAnomalies(CalculAnomalies calcul, LectureUniquePilotage lecture) {
        return new FiltrageAnomalies(calcul, lecture);
    }

    @Bean
    AnomaliesGestionnaire anomaliesGestionnaire(FiltrageAnomalies filtrage, Horloge horloge) {
        return new AnomaliesGestionnaire(filtrage, horloge);
    }

    @Bean
    ExporterAnomaliesGestionnaire exporterAnomaliesGestionnaire(FiltrageAnomalies filtrage, Horloge horloge, RenduAnomalies rendu) {
        return new ExporterAnomaliesGestionnaire(filtrage, horloge, rendu);
    }

    @Bean
    HorodatageTraitement horodatageTraitement(GenerateurIdentifiant identifiants, Horloge horloge) {
        return new HorodatageTraitement(identifiants, horloge);
    }

    @Bean
    TraiterAnomalieGestionnaire traiterAnomalieGestionnaire(CalculAnomalies calcul, TraitementsAnomaliesRepository traitements,
                                                            PorteeUtilisateur portee, HorodatageTraitement horodatage) {
        return new TraiterAnomalieGestionnaire(calcul, traitements, portee, horodatage);
    }

    @Bean
    LireParametresAnomaliesGestionnaire lireParametresAnomaliesGestionnaire(ParametresAnomaliesRepository parametres) {
        return new LireParametresAnomaliesGestionnaire(parametres);
    }

    @Bean
    RemplacerParametresAnomaliesGestionnaire remplacerParametresAnomaliesGestionnaire(ParametresAnomaliesRepository parametres,
                                                                                      PorteeUtilisateur portee, Horloge horloge) {
        return new RemplacerParametresAnomaliesGestionnaire(parametres, portee, horloge);
    }
}
