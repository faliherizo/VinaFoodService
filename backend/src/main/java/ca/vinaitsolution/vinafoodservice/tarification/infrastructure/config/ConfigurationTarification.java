package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.AccepterLignePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.ChargerListePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.ConvenirPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.CreerContratGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.RejeterLignePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.RemplacerParametresTarificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ArticlesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.FichiersListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ListePrixLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixEnVigueur;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ReferencesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ResumeQuarantaine;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireContratGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireListePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireParametresTarificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireReferencesTarificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireResumeQuarantaineGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerContratsGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerLignesPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerListesPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ContratRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ParametresTarificationRepository;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur.ContratRepositoryAdaptateur;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur.ListePrixRepositoryAdaptateur;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.ContratDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.ErreurLignePrixDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.LignePrixDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.ListePrixDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.PrixConvenuDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.SiteContratDepot;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemblage du module tarification : gestionnaires (sans Spring) et regroupements de dépendances. */
@Configuration
public class ConfigurationTarification {

    @Bean
    ListePrixRepositoryAdaptateur.Depots depotsListePrix(ListePrixDepot listes, LignePrixDepot lignes, ErreurLignePrixDepot erreurs) {
        return new ListePrixRepositoryAdaptateur.Depots(listes, lignes, erreurs);
    }

    @Bean
    ContratRepositoryAdaptateur.Depots depotsContrat(ContratDepot contrats, SiteContratDepot sites, PrixConvenuDepot prixConvenus) {
        return new ContratRepositoryAdaptateur.Depots(contrats, sites, prixConvenus);
    }

    @Bean
    ChargerListePrixGestionnaire.Sources sourcesChargement(FichiersListePrix fichiers, ReferencesTarification references,
                                                          ArticlesTarification articles, PrixEnVigueur prix) {
        return new ChargerListePrixGestionnaire.Sources(fichiers, references, articles, prix);
    }

    @Bean
    ChargerListePrixGestionnaire.Ecriture ecritureChargement(ListePrixRepository listes, ParametresTarificationRepository parametres,
                                                             GenerateurIdentifiant generateur, Horloge horloge) {
        return new ChargerListePrixGestionnaire.Ecriture(listes, parametres, generateur, horloge);
    }

    @Bean
    ChargerListePrixGestionnaire chargerListePrixGestionnaire(PorteeTarification portee, ChargerListePrixGestionnaire.Sources sources,
                                                              ChargerListePrixGestionnaire.Ecriture ecriture) {
        return new ChargerListePrixGestionnaire(portee, sources, ecriture);
    }

    @Bean
    AccepterLignePrixGestionnaire accepterLignePrixGestionnaire(ListePrixRepository listes, PorteeTarification portee, Horloge horloge) {
        return new AccepterLignePrixGestionnaire(listes, portee, horloge);
    }

    @Bean
    RejeterLignePrixGestionnaire rejeterLignePrixGestionnaire(ListePrixRepository listes, PorteeTarification portee, Horloge horloge) {
        return new RejeterLignePrixGestionnaire(listes, portee, horloge);
    }

    @Bean
    RemplacerParametresTarificationGestionnaire remplacerParametresTarificationGestionnaire(ParametresTarificationRepository parametres,
                                                                                            PorteeTarification portee, Horloge horloge) {
        return new RemplacerParametresTarificationGestionnaire(parametres, portee, horloge);
    }

    @Bean
    CreerContratGestionnaire.Outils outilsCreationContrat(GenerateurIdentifiant generateur, Horloge horloge) {
        return new CreerContratGestionnaire.Outils(generateur, horloge);
    }

    @Bean
    CreerContratGestionnaire creerContratGestionnaire(ContratRepository contrats, ReferencesTarification references,
                                                      PorteeTarification portee, CreerContratGestionnaire.Outils outils) {
        return new CreerContratGestionnaire(contrats, references, portee, outils);
    }

    @Bean
    ConvenirPrixGestionnaire convenirPrixGestionnaire(ContratRepository contrats, ArticlesTarification articles,
                                                      PorteeTarification portee, Horloge horloge) {
        return new ConvenirPrixGestionnaire(contrats, articles, portee, horloge);
    }

    @Bean
    LireReferencesTarificationGestionnaire lireReferencesTarificationGestionnaire(ReferencesTarification references,
                                                                                  PorteeTarification portee) {
        return new LireReferencesTarificationGestionnaire(references, portee);
    }

    @Bean
    LireParametresTarificationGestionnaire lireParametresTarificationGestionnaire(ParametresTarificationRepository parametres,
                                                                                  PorteeTarification portee) {
        return new LireParametresTarificationGestionnaire(parametres, portee);
    }

    @Bean
    LireResumeQuarantaineGestionnaire lireResumeQuarantaineGestionnaire(ResumeQuarantaine resume, PorteeTarification portee) {
        return new LireResumeQuarantaineGestionnaire(resume, portee);
    }

    @Bean
    ListerListesPrixGestionnaire listerListesPrixGestionnaire(ListePrixLecture lecture, PorteeTarification portee) {
        return new ListerListesPrixGestionnaire(lecture, portee);
    }

    @Bean
    LireListePrixGestionnaire lireListePrixGestionnaire(ListePrixLecture lecture, PorteeTarification portee) {
        return new LireListePrixGestionnaire(lecture, portee);
    }

    @Bean
    ListerLignesPrixGestionnaire listerLignesPrixGestionnaire(ListePrixLecture lecture, PorteeTarification portee) {
        return new ListerLignesPrixGestionnaire(lecture, portee);
    }

    @Bean
    ListerContratsGestionnaire listerContratsGestionnaire(ContratLecture lecture, PorteeTarification portee, Horloge horloge) {
        return new ListerContratsGestionnaire(lecture, portee, horloge);
    }

    @Bean
    LireContratGestionnaire lireContratGestionnaire(ContratLecture lecture, PorteeTarification portee, Horloge horloge) {
        return new LireContratGestionnaire(lecture, portee, horloge);
    }
}
