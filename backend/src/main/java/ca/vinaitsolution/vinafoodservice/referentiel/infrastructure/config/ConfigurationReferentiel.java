package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.DesignationCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.AppliquerGabaritGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.GabaritsReferentiels;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.DesignerCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.ActiverTypeIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.CreerTypeIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.DesactiverTypeIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.TypeIdentifiantLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.ListerTypesIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.VerifierIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.validator.CreerCorrespondanceValidator;
import ca.vinaitsolution.vinafoodservice.referentiel.application.validator.CreerTypeIdentifiantValidator;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.politique.PolitiquesValidationIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.TypeIdentifiantRepository;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.CreerCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.CreerCorrespondanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.CreerValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.ModifierCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.ModifierValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.ReactiverValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.SuspendreValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.RemplacerCorrespondanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.RetirerValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.CatalogueLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.LireCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.ListerCataloguesGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.ListerCorrespondancesGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.ListerValeursCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.ResoudreCodeGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.ValeurCatalogueRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Câblage du module : seule cette classe choisit les implémentations (inversion des dépendances). */
@Configuration
public class ConfigurationReferentiel {

    @Bean
    DesignerCatalogueGestionnaire designerCatalogueGestionnaire(DesignationCatalogueRepository designations, CatalogueRepository catalogues) {
        return new DesignerCatalogueGestionnaire(designations, catalogues);
    }

    @Bean
    PolitiquesValidationIdentifiant politiquesValidationIdentifiant() {
        return PolitiquesValidationIdentifiant.disponibles();
    }

    @Bean
    CreerTypeIdentifiantGestionnaire creerTypeIdentifiantGestionnaire(PolitiquesValidationIdentifiant politiques,
                                                                      TypeIdentifiantRepository types,
                                                                      GenerateurIdentifiant generateur) {
        return new CreerTypeIdentifiantGestionnaire(new CreerTypeIdentifiantValidator(politiques), types, generateur);
    }

    @Bean
    ActiverTypeIdentifiantGestionnaire activerTypeIdentifiantGestionnaire(TypeIdentifiantRepository types) {
        return new ActiverTypeIdentifiantGestionnaire(types);
    }

    @Bean
    DesactiverTypeIdentifiantGestionnaire desactiverTypeIdentifiantGestionnaire(TypeIdentifiantRepository types) {
        return new DesactiverTypeIdentifiantGestionnaire(types);
    }

    @Bean
    ListerTypesIdentifiantGestionnaire listerTypesIdentifiantGestionnaire(TypeIdentifiantLecture types) {
        return new ListerTypesIdentifiantGestionnaire(types);
    }

    @Bean
    VerifierIdentifiantGestionnaire verifierIdentifiantGestionnaire(TypeIdentifiantLecture types,
                                                                    PolitiquesValidationIdentifiant politiques) {
        return new VerifierIdentifiantGestionnaire(types, politiques);
    }

    @Bean
    CreerCatalogueGestionnaire creerCatalogueGestionnaire(CatalogueRepository catalogues,
                                                          GenerateurIdentifiant generateur, Horloge horloge) {
        return new CreerCatalogueGestionnaire(catalogues, generateur, horloge);
    }

    @Bean
    CreerValeurCatalogueGestionnaire creerValeurCatalogueGestionnaire(CatalogueRepository catalogues,
                                                                      ValeurCatalogueRepository valeurs,
                                                                      GenerateurIdentifiant generateur,
                                                                      Horloge horloge) {
        return new CreerValeurCatalogueGestionnaire(catalogues, valeurs, generateur, horloge);
    }

    @Bean
    ModifierValeurCatalogueGestionnaire modifierValeurCatalogueGestionnaire(ValeurCatalogueRepository valeurs) {
        return new ModifierValeurCatalogueGestionnaire(valeurs);
    }

    @Bean
    ModifierCatalogueGestionnaire modifierCatalogueGestionnaire(CatalogueRepository catalogues, Horloge horloge) {
        return new ModifierCatalogueGestionnaire(catalogues, horloge);
    }

    @Bean
    SuspendreValeurCatalogueGestionnaire suspendreValeurCatalogueGestionnaire(ValeurCatalogueRepository valeurs) {
        return new SuspendreValeurCatalogueGestionnaire(valeurs);
    }

    @Bean
    ReactiverValeurCatalogueGestionnaire reactiverValeurCatalogueGestionnaire(ValeurCatalogueRepository valeurs) {
        return new ReactiverValeurCatalogueGestionnaire(valeurs);
    }

    @Bean
    RetirerValeurCatalogueGestionnaire retirerValeurCatalogueGestionnaire(ValeurCatalogueRepository valeurs) {
        return new RetirerValeurCatalogueGestionnaire(valeurs);
    }

    @Bean
    CreerCorrespondanceValidator creerCorrespondanceValidator(CatalogueRepository catalogues,
                                                              ValeurCatalogueRepository valeurs, Horloge horloge) {
        return new CreerCorrespondanceValidator(catalogues, valeurs, horloge);
    }

    @Bean
    CreerCorrespondanceGestionnaire creerCorrespondanceGestionnaire(CreerCorrespondanceValidator validator,
                                                                    CorrespondanceRepository correspondances,
                                                                    GenerateurIdentifiant generateur) {
        return new CreerCorrespondanceGestionnaire(validator, correspondances, generateur);
    }

    @Bean
    RemplacerCorrespondanceGestionnaire remplacerCorrespondanceGestionnaire(ValeurCatalogueRepository valeurs,
                                                                            CorrespondanceRepository correspondances,
                                                                            GenerateurIdentifiant generateur) {
        return new RemplacerCorrespondanceGestionnaire(valeurs, correspondances, generateur);
    }

    @Bean
    ListerCataloguesGestionnaire listerCataloguesGestionnaire(CatalogueLecture lecture) {
        return new ListerCataloguesGestionnaire(lecture);
    }

    @Bean
    LireCatalogueGestionnaire lireCatalogueGestionnaire(CatalogueLecture lecture) {
        return new LireCatalogueGestionnaire(lecture);
    }

    @Bean
    ListerValeursCatalogueGestionnaire listerValeursCatalogueGestionnaire(CatalogueLecture lecture, Horloge horloge) {
        return new ListerValeursCatalogueGestionnaire(lecture, horloge);
    }

    @Bean
    ListerCorrespondancesGestionnaire listerCorrespondancesGestionnaire(CatalogueLecture lecture, Horloge horloge) {
        return new ListerCorrespondancesGestionnaire(lecture, horloge);
    }

    @Bean
    ResoudreCodeGestionnaire resoudreCodeGestionnaire(CatalogueLecture lecture, Horloge horloge) {
        return new ResoudreCodeGestionnaire(lecture, horloge);
    }

    @Bean
    AppliquerGabaritGestionnaire.Depots depotsGabarit(CatalogueRepository catalogues, ValeurCatalogueRepository valeurs) {
        return new AppliquerGabaritGestionnaire.Depots(catalogues, valeurs);
    }

    @Bean
    AppliquerGabaritGestionnaire appliquerGabaritGestionnaire(GabaritsReferentiels gabarits, AppliquerGabaritGestionnaire.Depots depots,
                                                              GenerateurIdentifiant generateur, Horloge horloge) {
        return new AppliquerGabaritGestionnaire(gabarits, depots, generateur, horloge);
    }
}
