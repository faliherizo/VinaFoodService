package ca.vinaitsolution.vinafoodservice.cout.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.cout.application.commande.gestionnaire.RemplacerBornesGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.port.BornesLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.SitesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.DenreesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.DeviseCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.FournisseursSite;
import ca.vinaitsolution.vinafoodservice.cout.application.port.OffresSite;
import ca.vinaitsolution.vinafoodservice.cout.application.port.TypesPlatCout;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ChiffrageDesRecettes;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ContexteLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.validator.BornesValidation;
import ca.vinaitsolution.vinafoodservice.cout.application.service.SourcesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.CoutVarianteGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.CoutsRecettesGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.CoutsSelectionGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.FournisseursSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.ListerBornesGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.domaine.politique.PolitiqueOffreLaMoinsChere;
import ca.vinaitsolution.vinafoodservice.cout.domaine.port.BornesIntervalleRepository;
import ca.vinaitsolution.vinafoodservice.cout.domaine.service.CalculCoutRecette;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemblage du module coût : la politique d'offre retenue est une donnée de configuration (ADR 0116). */
@Configuration
public class ConfigurationCout {

    @Bean
    CalculCoutRecette calculCoutRecette() {
        return new CalculCoutRecette(new PolitiqueOffreLaMoinsChere());
    }

    @Bean
    ContexteLecture contexteLectureCout(PorteeUtilisateur portee, SitesCout sites, Horloge horloge) {
        return new ContexteLecture(portee, sites, horloge);
    }

    @Bean
    SourcesCout sourcesCout(FournisseursSite fournisseurs, CompositionsCout compositions, DenreesCout denrees, OffresSite offres) {
        return new SourcesCout(fournisseurs, compositions, denrees, offres);
    }

    @Bean
    ChiffrageDesRecettes chiffrageDesRecettes(SourcesCout sources, BornesLecture bornes, CalculCoutRecette calcul, DeviseCout devise) {
        return new ChiffrageDesRecettes(sources, bornes, calcul, devise);
    }

    @Bean
    CoutsRecettesGestionnaire coutsRecettesGestionnaire(ChiffrageDesRecettes chiffrage, ContexteLecture contexte) {
        return new CoutsRecettesGestionnaire(chiffrage, contexte);
    }

    @Bean
    CoutsSelectionGestionnaire coutsSelectionGestionnaire(ChiffrageDesRecettes chiffrage, ContexteLecture contexte) {
        return new CoutsSelectionGestionnaire(chiffrage, contexte);
    }

    @Bean
    CoutVarianteGestionnaire coutVarianteGestionnaire(ChiffrageDesRecettes chiffrage, ContexteLecture contexte) {
        return new CoutVarianteGestionnaire(chiffrage, contexte);
    }

    @Bean
    FournisseursSiteGestionnaire fournisseursSiteGestionnaire(FournisseursSite fournisseurs, ContexteLecture contexte) {
        return new FournisseursSiteGestionnaire(fournisseurs, contexte);
    }

    @Bean
    ListerBornesGestionnaire listerBornesGestionnaire(BornesLecture bornes, DeviseCout devise) {
        return new ListerBornesGestionnaire(bornes, devise);
    }

    @Bean
    RemplacerBornesGestionnaire remplacerBornesGestionnaire(BornesIntervalleRepository bornes, TypesPlatCout typesPlat,
                                                            PorteeUtilisateur portee, Horloge horloge) {
        return new RemplacerBornesGestionnaire(bornes, new BornesValidation(typesPlat), portee, horloge);
    }
}
