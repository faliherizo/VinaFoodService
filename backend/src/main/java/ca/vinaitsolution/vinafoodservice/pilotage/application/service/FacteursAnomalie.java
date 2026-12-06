package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Facteurs publiés d'une anomalie (ADR 0104), dans l'ordre d'ajout ; nombres écrits sans zéros superflus. */
final class FacteursAnomalie {

    private final List<Alerte.Facteur> facteurs = new ArrayList<>();

    FacteursAnomalie texte(String code, String valeur) {
        facteurs.add(new Alerte.Facteur(code, valeur));
        return this;
    }

    FacteursAnomalie nombre(String code, BigDecimal valeur) {
        return texte(code, valeur.stripTrailingZeros().toPlainString());
    }

    FacteursAnomalie entier(String code, long valeur) {
        return texte(code, Long.toString(valeur));
    }

    List<Alerte.Facteur> liste() {
        return List.copyOf(facteurs);
    }
}
