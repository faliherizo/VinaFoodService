package ca.vinaitsolution.vinafoodservice.prevision.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NombrePresences;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PresenceReelleId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Nombre de personnes réellement servies à un repas d'un site (VF-16, CA-1). Une seule par site, jour et type de repas : une
 * nouvelle saisie la corrige, en retenant son auteur et son instant.
 */
public record PresenceReelle(PresenceReelleId id, LocataireId locataire, Repas repas, NombrePresences nombre, Saisie saisie) {

    /** Le repas : site, jour et type. */
    public record Repas(SiteId site, LocalDate jour, TypeRepasId type) {

        public Repas {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(type, "type");
        }
    }

    /** Qui a saisi, et quand. */
    public record Saisie(Acteur par, Instant le) {

        public Saisie {
            Objects.requireNonNull(par, "par");
            Objects.requireNonNull(le, "le");
        }
    }

    public PresenceReelle {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(repas, "repas");
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(saisie, "saisie");
    }

    /** La même présence, corrigée : l'identifiant est conservé. */
    public PresenceReelle corrigee(NombrePresences nouveau, Saisie nouvelle) {
        return new PresenceReelle(id, locataire, repas, nouveau, nouvelle);
    }
}
