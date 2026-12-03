package ca.vinaitsolution.vinafoodservice.bdd.socle;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Objects;

/**
 * Jeu de données d'une fonctionnalité ({@code src/bdd/resources/donnees/<nom>.json}) : aucune valeur métier dans le code des étapes.
 * Un chemin absent est une erreur explicite (le jeu est validé à l'usage, comme {@code e2e/src/donnees.ts}).
 */
public final class JeuDeDonnees {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final String nom;
    private final JsonNode racine;

    private JeuDeDonnees(String nom, JsonNode racine) {
        this.nom = nom;
        this.racine = racine;
    }

    public static JeuDeDonnees charger(String nom) {
        String chemin = "/donnees/" + nom + ".json";
        try (InputStream flux = Objects.requireNonNull(JeuDeDonnees.class.getResourceAsStream(chemin), "Jeu de données absent : " + chemin)) {
            return new JeuDeDonnees(nom, JSON.readTree(flux));
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }

    /** Nœud au chemin pointé (« /installations/0/code ») ; absent : erreur qui nomme le jeu et le chemin. */
    public JsonNode noeud(String pointeur) {
        JsonNode noeud = racine.at(pointeur);
        if (noeud.isMissingNode()) {
            throw new IllegalStateException("Jeu « " + nom + " » : " + pointeur + " absent");
        }
        return noeud;
    }

    public String texte(String pointeur) {
        return noeud(pointeur).asString();
    }

    /** Le nœud sérialisé en JSON (corps d'une requête, gabarits {@code ${…}} compris). */
    public String json(String pointeur) {
        return JSON.writeValueAsString(noeud(pointeur));
    }
}
