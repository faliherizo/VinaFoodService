package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Alerte métier calculée à la lecture (EF-47, ADR 0149) : son type, sa gravité, le site, l'objet visé, son échéance s'il y en a
 * une, et les facteurs qui l'expliquent (ADR 0104 : lot, échéance, seuil appliqué, quantité…). Le repère distingue deux
 * occurrences d'une même alerte sur un même objet (péremption, compte, jour, semaine) : la clé qui en découle porte les accusés.
 */
public record Alerte(Constat constat, UUID siteId, Objet objet, Optional<LocalDate> echeance, List<Facteur> facteurs) {

    /** Type, gravité et repère de l'occurrence. */
    public record Constat(TypeAlerte type, GraviteAlerte gravite, String repere) {

        public Constat {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(gravite, "gravite");
            Objects.requireNonNull(repere, "repere");
        }
    }

    /** Objet visé : nature, identifiant et nom affiché. */
    public record Objet(NatureObjetAlerte nature, UUID id, String nom) {

        public Objet {
            Objects.requireNonNull(nature, "nature");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(nom, "nom");
        }
    }

    /** Facteur publié : code stable et valeur écrite (date ISO, nombre décimal ou texte, selon le code). */
    public record Facteur(String code, String valeur) {

        public Facteur {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(valeur, "valeur");
        }
    }

    public Alerte {
        Objects.requireNonNull(constat, "constat");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(objet, "objet");
        Objects.requireNonNull(echeance, "echeance");
        facteurs = List.copyOf(facteurs);
    }

    public TypeAlerte type() {
        return constat.type();
    }

    public GraviteAlerte gravite() {
        return constat.gravite();
    }

    /** Clé stable de l'occurrence : type, nature et objet, repère. */
    public String cle() {
        return String.join(":", constat.type().name(), objet.nature().name(), objet.id().toString(), constat.repere());
    }
}
