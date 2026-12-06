package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Anomalie détectée à la lecture (EF-63, ADR 0155) : son type, sa gravité, le site, la donnée visée, le jour qu'elle concerne, les
 * facteurs qui l'expliquent (ADR 0104 : valeur, attendu, intervalle, nombre de corrections, rôles des auteurs — jamais leur nom) et
 * les analyses qu'elle peut fausser. Le repère distingue deux occurrences sur une même donnée ; la clé qui en découle porte les
 * traitements.
 */
public record Anomalie(Constat constat, UUID siteId, Objet objet, LocalDate jour, List<Alerte.Facteur> facteurs,
                       Set<AnalyseFaussee> faussees) {

    /** Type, gravité et repère de l'occurrence. */
    public record Constat(TypeAnomalie type, GraviteAlerte gravite, String repere) {

        public Constat {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(gravite, "gravite");
            Objects.requireNonNull(repere, "repere");
        }
    }

    /** Donnée visée : nature, clé stable (celle de la saisie tracée) et nom affiché. */
    public record Objet(NatureObjetAnomalie nature, String cle, String nom) {

        public Objet {
            Objects.requireNonNull(nature, "nature");
            Objects.requireNonNull(cle, "cle");
            Objects.requireNonNull(nom, "nom");
        }
    }

    public Anomalie {
        Objects.requireNonNull(constat, "constat");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(objet, "objet");
        Objects.requireNonNull(jour, "jour");
        facteurs = List.copyOf(facteurs);
        faussees = Set.copyOf(faussees);
    }

    public TypeAnomalie type() {
        return constat.type();
    }

    public GraviteAlerte gravite() {
        return constat.gravite();
    }

    /** Clé stable de l'occurrence : type, nature, donnée, repère. */
    public String cle() {
        return String.join(":", constat.type().name(), objet.nature().name(), objet.cle(), constat.repere());
    }

    /** Identifiant stable dérivé de la clé (UUID de nom), pour désigner l'anomalie comme objet d'une alerte. */
    public UUID identifiant() {
        return UUID.nameUUIDFromBytes(cle().getBytes(StandardCharsets.UTF_8));
    }
}
