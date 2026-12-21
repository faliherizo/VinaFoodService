package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.AjusterInventaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.CommencerPriseGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.CompterGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.CongelerGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.ConsignerPerteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.ConsignerProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.InscrireLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.RemplacerParametresInventaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.RetirerCongelationGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.TerminerPriseGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CompositionsInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LieuxInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsOrigineLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ParametresInventaireLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PrisesLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ReferencesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SerialisationInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SitesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SurplusInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.BilanSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.CongelationsSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.LignePriseGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.LignesPriseGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.LireParametresInventaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.LirePriseGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.LotsSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.MouvementsSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.PositionsSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.PrisesSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.ReferencesCongelationGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.ReferencesInventaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.SyntheseSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.ValeursSitesGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EcritureMouvements;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EnvironnementEcriture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LignesDePrise;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.RegistreLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.SourcesReferencesCongelation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.AjustementValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.ComptageValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.CongelationValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.LotValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueConsommationLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueConsommationPremierPerime;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueValorisation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueValorisationCoutMoyenPondere;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.CongelationRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.ParametresInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.PriseInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur.SerialisationInventaireAdaptateur;
import jakarta.persistence.EntityManager;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur.CongelationsHorsLigneAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;

/**
 * Assemblage du module inventaire : la méthode de valorisation (ADR 0124) et l'ordre de consommation des lots (ADR 0132) sont des
 * données de configuration.
 */
@Configuration
public class ConfigurationInventaire {

    /** Attente bornée du verrou des écritures d'un site (comme celui des chargements de prix, VF-03c). */
    static final Duration ATTENTE_VERROU = Duration.ofSeconds(15);

    @Bean
    PolitiqueValorisation politiqueValorisation() {
        return new PolitiqueValorisationCoutMoyenPondere();
    }

    /** Transaction dédiée en {@code READ COMMITTED} : la position lue après le verrou voit les écritures du détenteur précédent. */
    @Bean
    SerialisationInventaire serialisationInventaire(PlatformTransactionManager transactions, VerrouTransactionnel verrou, PorteeLocataire portee) {
        TransactionTemplate transaction = new TransactionTemplate(transactions);
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        return new SerialisationInventaireAdaptateur(transaction, verrou, portee, ATTENTE_VERROU);
    }

    @Bean
    ContexteInventaire contexteInventaire(PorteeUtilisateur portee, SitesInventaire sites) {
        return new ContexteInventaire(portee, sites);
    }

    /** Premier périmé, premier sorti (ADR 0132) : l'ordre de consommation des lots est une donnée de configuration. */
    @Bean
    PolitiqueConsommationLots politiqueConsommationLots() {
        return new PolitiqueConsommationPremierPerime();
    }

    @Bean
    RegistreLots registreLots(LotRepository lots, PolitiqueConsommationLots politique, GenerateurIdentifiant identifiants) {
        return new RegistreLots(lots, politique, identifiants);
    }

    @Bean
    EcritureMouvements ecritureMouvements(MouvementRepository mouvements, PolitiqueValorisation politique,
                                          GenerateurIdentifiant identifiants, RegistreLots lots) {
        return new EcritureMouvements(mouvements, politique, identifiants, lots);
    }

    @Bean
    LotValidation lotValidation(DenreesInventaire denrees, LieuxInventaire lieux) {
        return new LotValidation(denrees, lieux);
    }

    @Bean
    LecturesLots lecturesLots(LotsLecture lots, CongelationsLecture congelations, LieuxInventaire lieux, Horloge horloge) {
        return new LecturesLots(lots, congelations, lieux, horloge);
    }

    @Bean
    InscrireLotGestionnaire inscrireLotGestionnaire(ContexteInventaire contexte, LotValidation validation,
                                                    EnvironnementEcriture environnement) {
        return new InscrireLotGestionnaire(contexte, validation, environnement);
    }

    @Bean
    CongelationValidation.Sources sourcesCongelation(ReferencesInventaire references, SurplusInventaire surplus, RegistreLots lots) {
        return new CongelationValidation.Sources(references, surplus, lots);
    }

    @Bean
    CongelationValidation congelationValidation(LotValidation lots, CongelationValidation.Sources sources, Horloge horloge) {
        return new CongelationValidation(lots, sources, horloge);
    }

    @Bean
    CongelerGestionnaire congelerGestionnaire(ContexteInventaire contexte, CongelationValidation validation,
                                              CongelationRepository congelations, EnvironnementEcriture environnement) {
        return new CongelerGestionnaire(contexte, validation, congelations, environnement);
    }

    @Bean
    RetirerCongelationGestionnaire retirerCongelationGestionnaire(ContexteInventaire contexte, CongelationRepository congelations,
                                                                  EnvironnementEcriture environnement) {
        return new RetirerCongelationGestionnaire(contexte, congelations, environnement);
    }

    @Bean
    LotsSiteGestionnaire lotsSiteGestionnaire(ContexteInventaire contexte, LecturesLots lots, LecturesInventaire lectures,
                                              DenreesInventaire denrees) {
        return new LotsSiteGestionnaire(contexte, lots, lectures, denrees);
    }

    @Bean
    CongelationsSiteGestionnaire congelationsSiteGestionnaire(ContexteInventaire contexte, LecturesLots lots,
                                                              LecturesInventaire lectures) {
        return new CongelationsSiteGestionnaire(contexte, lots, lectures);
    }

    @Bean
    SourcesReferencesCongelation sourcesReferencesCongelation(ReferencesInventaire references, SurplusInventaire surplus,
                                                                           CongelationRepository congelations) {
        return new SourcesReferencesCongelation(references, surplus, congelations);
    }

    @Bean
    ReferencesCongelationGestionnaire referencesCongelationGestionnaire(ContexteInventaire contexte, LecturesLots lots,
                                                                        SourcesReferencesCongelation sources) {
        return new ReferencesCongelationGestionnaire(contexte, lots, sources);
    }

    @Bean
    EnvironnementEcriture environnementEcritureInventaire(SerialisationInventaire serialisation, EcritureMouvements ecriture,
                                                          Horloge horloge, GenerateurIdentifiant identifiants) {
        return new EnvironnementEcriture(serialisation, ecriture, horloge, identifiants);
    }

    @Bean
    LecturesInventaire lecturesInventaire(MouvementsLecture mouvements, PrisesLecture prises, ParametresInventaireLecture parametres,
                                          AnnuaireAuteurs annuaire) {
        return new LecturesInventaire(mouvements, prises, parametres, annuaire);
    }

    @Bean
    AjusterInventaireGestionnaire ajusterInventaireGestionnaire(ContexteInventaire contexte, DenreesInventaire denrees,
                                                                ReferencesInventaire references, EnvironnementEcriture environnement) {
        return new AjusterInventaireGestionnaire(contexte, new AjustementValidation(denrees, references), environnement);
    }

    @Bean
    EnregistrerMouvementGestionnaire enregistrerMouvementGestionnaire(DenreesInventaire denrees, EnvironnementEcriture environnement,
                                                                      LotValidation lots) {
        return new EnregistrerMouvementGestionnaire(denrees, environnement, lots);
    }

    @Bean
    CommencerPriseGestionnaire commencerPriseGestionnaire(ContexteInventaire contexte, ReferencesInventaire references,
                                                          PriseInventaireRepository prises, EnvironnementEcriture environnement) {
        return new CommencerPriseGestionnaire(contexte, references, prises, environnement);
    }

    @Bean
    CompterGestionnaire.Depots depotsComptage(PriseInventaireRepository prises, ParametresInventaireRepository parametres) {
        return new CompterGestionnaire.Depots(prises, parametres);
    }

    @Bean
    CompterGestionnaire compterGestionnaire(ContexteInventaire contexte, DenreesInventaire denrees, CompterGestionnaire.Depots depots,
                                            EnvironnementEcriture environnement) {
        return new CompterGestionnaire(contexte, new ComptageValidation(denrees), depots, environnement);
    }

    @Bean
    TerminerPriseGestionnaire terminerPriseGestionnaire(ContexteInventaire contexte, PriseInventaireRepository prises,
                                                        DenreesInventaire denrees, EnvironnementEcriture environnement) {
        return new TerminerPriseGestionnaire(contexte, prises, denrees, environnement);
    }

    @Bean
    RemplacerParametresInventaireGestionnaire remplacerParametresInventaireGestionnaire(ParametresInventaireRepository parametres,
                                                                                        PorteeUtilisateur portee, Horloge horloge) {
        return new RemplacerParametresInventaireGestionnaire(parametres, portee, horloge);
    }

    @Bean
    ValeursSitesGestionnaire valeursSitesGestionnaire(ContexteInventaire contexte, MouvementsLecture mouvements) {
        return new ValeursSitesGestionnaire(contexte, mouvements);
    }

    @Bean
    SyntheseSiteGestionnaire syntheseSiteGestionnaire(ContexteInventaire contexte, LecturesInventaire lectures) {
        return new SyntheseSiteGestionnaire(contexte, lectures);
    }

    @Bean
    PositionsSiteGestionnaire positionsSiteGestionnaire(ContexteInventaire contexte, LecturesInventaire lectures, DenreesInventaire denrees) {
        return new PositionsSiteGestionnaire(contexte, lectures, denrees);
    }

    @Bean
    MouvementsSiteGestionnaire mouvementsSiteGestionnaire(ContexteInventaire contexte, LecturesInventaire lectures,
                                                          DenreesInventaire denrees) {
        return new MouvementsSiteGestionnaire(contexte, lectures, denrees);
    }

    @Bean
    BilanSiteGestionnaire bilanSiteGestionnaire(ContexteInventaire contexte, MouvementsLecture mouvements, DenreesInventaire denrees,
                                                Horloge horloge) {
        return new BilanSiteGestionnaire(contexte, mouvements, denrees, horloge);
    }

    @Bean
    PrisesSiteGestionnaire prisesSiteGestionnaire(ContexteInventaire contexte, LecturesInventaire lectures) {
        return new PrisesSiteGestionnaire(contexte, lectures);
    }

    @Bean
    LirePriseGestionnaire lirePriseGestionnaire(ContexteInventaire contexte, LecturesInventaire lectures) {
        return new LirePriseGestionnaire(contexte, lectures);
    }

    @Bean
    LignesDePrise lignesDePrise(ContexteInventaire contexte, LecturesInventaire lectures, DenreesInventaire denrees) {
        return new LignesDePrise(contexte, lectures, denrees);
    }

    @Bean
    LignesPriseGestionnaire lignesPriseGestionnaire(LignesDePrise lignes) {
        return new LignesPriseGestionnaire(lignes);
    }

    @Bean
    LignePriseGestionnaire lignePriseGestionnaire(LignesDePrise lignes) {
        return new LignePriseGestionnaire(lignes);
    }

    @Bean
    LireParametresInventaireGestionnaire lireParametresInventaireGestionnaire(ParametresInventaireLecture parametres) {
        return new LireParametresInventaireGestionnaire(parametres);
    }

    @Bean
    ReferencesInventaireGestionnaire referencesInventaireGestionnaire(ReferencesInventaire references) {
        return new ReferencesInventaireGestionnaire(references);
    }

    @Bean
    ConsignerPerteGestionnaire consignerPerteGestionnaire(EnregistrerMouvementGestionnaire enregistrement, MouvementsOrigineLecture origines,
                                                          Horloge horloge) {
        return new ConsignerPerteGestionnaire(enregistrement, origines, horloge);
    }

    @Bean
    ConsignerProductionGestionnaire consignerProductionGestionnaire(EnregistrerMouvementGestionnaire enregistrement,
                                                                    CompositionsInventaire compositions, Horloge horloge) {
        return new ConsignerProductionGestionnaire(enregistrement, compositions, horloge);
    }

    /** Port publié à la synchronisation de la tablette (VF-40, ADR 0168) : registre de congélation du site et saisies rejouées. */
    @Bean
    CongelationsHorsLigne congelationsHorsLigne(CongelationsHorsLigneAdaptateur.Lectures lectures,
                                                CongelationsHorsLigneAdaptateur.Commandes commandes, EntityManager entites,
                                                PorteeLocataire portee) {
        return new CongelationsHorsLigneAdaptateur(lectures, commandes, entites, portee);
    }

    @Bean
    CongelationsHorsLigneAdaptateur.Lectures lecturesCongelationsHorsLigne(ReferencesCongelationGestionnaire references,
                                                                          CongelationsSiteGestionnaire registre) {
        return new CongelationsHorsLigneAdaptateur.Lectures(references, registre);
    }

    @Bean
    CongelationsHorsLigneAdaptateur.Commandes commandesCongelationsHorsLigne(CongelerGestionnaire congeler,
                                                                            RetirerCongelationGestionnaire retirer) {
        return new CongelationsHorsLigneAdaptateur.Commandes(congeler, retirer);
    }
}
