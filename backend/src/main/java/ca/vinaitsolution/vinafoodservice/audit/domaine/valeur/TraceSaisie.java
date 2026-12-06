package ca.vinaitsolution.vinafoodservice.audit.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Trace d'une saisie opérationnelle (EF-62, ADR 0156), en ajout seul : nature (« module.saisie »), objet saisi (deux traces du même
 * objet : la seconde en est une correction), site et jour concernés, valeur saisie, contenu aplati (borné) et signature — l'auteur,
 * désigné par son sujet stable, jamais par son nom, et l'instant.
 */
public record TraceSaisie(UUID id, String nature, Repere repere, Optional<BigDecimal> valeur, SortedMap<String, String> contenu,
                          Signature signature) {

    /** Champs du contenu gardés au plus (les premiers dans l'ordre des chemins). */
    public static final int CONTENU_MAX = 60;
    /** Longueur gardée d'une valeur du contenu. */
    public static final int TEXTE_MAX = 200;
    public static final int OBJET_MAX = 300;
    private static final Pattern NATURE = Pattern.compile("[a-z][a-z-]*\\.[a-z][a-z-]*");

    /** Objet saisi, site et jour concernés (vides si la saisie n'en porte pas). */
    public record Repere(String objet, Optional<UUID> site, Optional<LocalDate> jour) {

        /** @throws IllegalArgumentException si l'objet est vide ou trop long */
        public Repere {
            Objects.requireNonNull(objet, "objet");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jour, "jour");
            if (objet.isBlank() || objet.length() > OBJET_MAX) {
                throw new IllegalArgumentException("objet de saisie vide ou trop long");
            }
        }
    }

    /** Auteur de la saisie et instant. */
    public record Signature(Acteur auteur, Instant le) {

        public Signature {
            Objects.requireNonNull(auteur, "auteur");
            Objects.requireNonNull(le, "le");
        }
    }

    /** @throws IllegalArgumentException si la nature n'a pas la forme « module.saisie » */
    public TraceSaisie {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(repere, "repere");
        Objects.requireNonNull(valeur, "valeur");
        Objects.requireNonNull(signature, "signature");
        if (!NATURE.matcher(nature).matches() || nature.length() > 80) {
            throw new IllegalArgumentException("nature de saisie invalide");
        }
        contenu = borne(contenu);
    }

    private static SortedMap<String, String> borne(Map<String, String> contenu) {
        SortedMap<String, String> borne = new TreeMap<>();
        new TreeMap<>(contenu).entrySet().stream().limit(CONTENU_MAX).forEach(champ -> borne.put(champ.getKey(),
                champ.getValue().length() > TEXTE_MAX ? champ.getValue().substring(0, TEXTE_MAX) : champ.getValue()));
        return Collections.unmodifiableSortedMap(borne);
    }
}
