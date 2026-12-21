package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Gabarit d'un type de données repris (VF-29) : code du type (« denrees »…), rang d'affichage, colonnes dans l'ordre du fichier et
 * clé naturelle d'une ligne (ce qui rend un lot rejouable sans doublon). Un type daté accepte une date d'ouverture au dépôt (VF-64).
 */
public record GabaritRepriseVue(String type, int rang, List<ColonneRepriseVue> colonnes, String cleNaturelle, boolean estDate) {

    public GabaritRepriseVue {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(cleNaturelle, "cleNaturelle");
        colonnes = List.copyOf(colonnes);
        if (colonnes.isEmpty()) {
            throw new IllegalArgumentException("Un gabarit a au moins une colonne");
        }
    }

    /** Gabarit d'un type dont les données ne se datent pas. */
    public GabaritRepriseVue(String type, int rang, List<ColonneRepriseVue> colonnes, String cleNaturelle) {
        this(type, rang, colonnes, cleNaturelle, false);
    }

    /** En-têtes admis : fr-CA (qui fait foi), puis en-CA. */
    public List<List<String>> entetes() {
        return List.of(colonnes.stream().map(colonne -> colonne.nomFr().toLowerCase(Locale.ROOT)).toList(),
                colonnes.stream().map(colonne -> colonne.nomEn().toLowerCase(Locale.ROOT)).toList());
    }
}
