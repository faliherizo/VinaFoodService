package ca.vinaitsolution.vinafoodservice.finance.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.AjouterTauxChangeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.EcrituresLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ParametresFinanceLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TauxChangeLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerTauxChangeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.service.DeviseTenue;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PiecesComptables;
import ca.vinaitsolution.vinafoodservice.finance.application.service.TauxEnVigueur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TauxChangeRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Câblage de la devise de tenue et du référentiel des taux de change (VF-44 ; ADR 0172). */
@Configuration
public class ConfigurationDevises {

    @Bean
    DeviseTenue deviseTenue(ParametresFinanceLecture parametres) {
        return new DeviseTenue(parametres);
    }

    @Bean
    TauxEnVigueur tauxEnVigueur(DeviseTenue tenue, TauxChangeRepository taux) {
        return new TauxEnVigueur(tenue, taux);
    }

    @Bean
    PiecesComptables piecesComptables(BudgetsLecture budgets, EcrituresLecture ecritures) {
        return new PiecesComptables(budgets, ecritures);
    }

    @Bean
    AjouterTauxChangeGestionnaire ajouterTauxChangeGestionnaire(TauxChangeRepository taux, DeviseTenue tenue, Horloge horloge,
                                                                GenerateurIdentifiant identifiants) {
        return new AjouterTauxChangeGestionnaire(taux, tenue, horloge, identifiants);
    }

    @Bean
    ListerTauxChangeGestionnaire listerTauxChangeGestionnaire(TauxChangeLecture lecture) {
        return new ListerTauxChangeGestionnaire(lecture);
    }
}
