package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Facteurs publiés d'une alerte (ADR 0104), écrits sans perte : dates ISO, nombres décimaux sans zéros superflus, textes. */
public final class FacteursAlerte {

    public static final String PEREMPTION = "PEREMPTION";
    public static final String DATE_LIMITE = "DATE_LIMITE";
    public static final String JOURS_RESTANTS = "JOURS_RESTANTS";
    public static final String SEUIL_JOURS = "SEUIL_JOURS";
    public static final String QUANTITE_RESTANTE = "QUANTITE_RESTANTE";
    public static final String UNITE = "UNITE";
    public static final String NUMERO_LOT = "NUMERO_LOT";
    public static final String PORTIONS = "PORTIONS";
    public static final String SEUIL_PORTIONS = "SEUIL_PORTIONS";
    public static final String STOCK_THEORIQUE = "STOCK_THEORIQUE";
    public static final String NIVEAU_CRITIQUE = "NIVEAU_CRITIQUE";
    public static final String MARGE_POURCENTAGE = "MARGE_POURCENTAGE";
    public static final String QUANTITE_COMPTEE = "QUANTITE_COMPTEE";
    public static final String COMPTE_LE = "COMPTE_LE";
    public static final String ECART_POURCENTAGE = "ECART_POURCENTAGE";
    public static final String SEUIL_POURCENTAGE = "SEUIL_POURCENTAGE";
    public static final String PORTIONS_PERDUES = "PORTIONS_PERDUES";
    public static final String PORTIONS_SERVIES = "PORTIONS_SERVIES";
    public static final String PERIODE_DU = "PERIODE_DU";
    public static final String PERIODE_AU = "PERIODE_AU";

    private final List<Alerte.Facteur> facteurs = new ArrayList<>();

    public FacteursAlerte date(String code, LocalDate valeur) {
        facteurs.add(new Alerte.Facteur(code, valeur.toString()));
        return this;
    }

    public FacteursAlerte nombre(String code, BigDecimal valeur) {
        facteurs.add(new Alerte.Facteur(code, valeur.stripTrailingZeros().toPlainString()));
        return this;
    }

    public FacteursAlerte entier(String code, long valeur) {
        facteurs.add(new Alerte.Facteur(code, Long.toString(valeur)));
        return this;
    }

    public FacteursAlerte texte(String code, Optional<String> valeur) {
        valeur.ifPresent(texte -> facteurs.add(new Alerte.Facteur(code, texte)));
        return this;
    }

    public List<Alerte.Facteur> liste() {
        return List.copyOf(facteurs);
    }
}
