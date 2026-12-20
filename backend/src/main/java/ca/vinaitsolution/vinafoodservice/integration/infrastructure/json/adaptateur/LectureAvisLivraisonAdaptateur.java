package ca.vinaitsolution.vinafoodservice.integration.infrastructure.json.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.application.port.LectureAvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProduit;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroLotAnnonce;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Schéma de l'avis de livraison (OWASP API8 ; ADR 0158), contrôlé aux frontières : un objet aux seuls champs {@code numeroAvis},
 * {@code numeroCommande}, {@code livraisonPrevue} (facultatif, AAAA-MM-JJ) et {@code lignes} ; chaque ligne aux seuls champs
 * {@code codeProduit}, {@code quantite} (nombre), {@code remplace}, {@code lot} et {@code peremption} (AAAA-MM-JJ), ces trois derniers
 * facultatifs. Au plus {@value #TAILLE_MAXIMALE} octets. Tout champ
 * inconnu, type inattendu ou corps illisible refuse l'avis entier ; les valeurs sont ensuite contrôlées par leurs objets valeur.
 */
public class LectureAvisLivraisonAdaptateur implements LectureAvisLivraison {

    public static final int TAILLE_MAXIMALE = 262_144;
    static final String ILLISIBLE = "integration.echanges.avis-illisible";
    private static final Set<String> CHAMPS = Set.of("numeroAvis", "numeroCommande", "livraisonPrevue", "lignes");
    private static final Set<String> CHAMPS_LIGNE = Set.of("codeProduit", "quantite", "remplace", "lot", "peremption");

    private final JsonMapper json;

    public LectureAvisLivraisonAdaptateur(JsonMapper json) {
        this.json = json;
    }

    @Override
    public ContenuAvis lire(byte[] corps) {
        if (corps.length == 0 || corps.length > TAILLE_MAXIMALE) {
            throw illisible();
        }
        JsonNode avis = arbre(corps);
        if (!avis.isObject() || !CHAMPS.containsAll(avis.propertyNames()) || !avis.path("lignes").isArray()) {
            throw illisible();
        }
        List<LigneAvis> lignes = new ArrayList<>();
        for (JsonNode ligne : avis.path("lignes")) {
            lignes.add(ligne(ligne));
        }
        return new ContenuAvis(new NumeroAvis(texte(avis, "numeroAvis").orElse(null)), texte(avis, "numeroCommande").orElse(null),
                date(avis), lignes);
    }

    private JsonNode arbre(byte[] corps) {
        try {
            return json.readTree(corps);
        } catch (JacksonException illisible) {
            throw illisible();
        }
    }

    private static LigneAvis ligne(JsonNode ligne) {
        if (!ligne.isObject() || !CHAMPS_LIGNE.containsAll(ligne.propertyNames()) || !ligne.path("quantite").isNumber()) {
            throw illisible();
        }
        BigDecimal quantite = ligne.path("quantite").decimalValue();
        return new LigneAvis(new CodeProduit(texte(ligne, "codeProduit").orElse(null)), quantite,
                texte(ligne, "remplace").map(CodeProduit::new), new LigneAvis.Tracabilite(texte(ligne, "lot").map(NumeroLotAnnonce::new),
                date(ligne, "peremption")));
    }

    private static Optional<LocalDate> date(JsonNode avis) {
        return date(avis, "livraisonPrevue");
    }

    private static Optional<LocalDate> date(JsonNode noeud, String champ) {
        try {
            return texte(noeud, champ).map(LocalDate::parse);
        } catch (DateTimeParseException illisible) {
            throw ValidationEchouee.surLeChamp(champ, ILLISIBLE);
        }
    }

    /** Texte d'un champ ; un champ présent d'un autre type que texte refuse l'avis. */
    private static Optional<String> texte(JsonNode noeud, String champ) {
        JsonNode valeur = noeud.path(champ);
        if (valeur.isMissingNode() || valeur.isNull()) {
            return Optional.empty();
        }
        if (!valeur.isString()) {
            throw illisible();
        }
        return Optional.of(valeur.asString());
    }

    private static ValidationEchouee illisible() {
        return ValidationEchouee.surLeChamp("corps", ILLISIBLE);
    }
}
