package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Mets offerts à un repas d'un site selon le menu approuvé qui sert ce jour (VF-18). Le menu lit déjà la prévision (popularité,
 * rotations) : ce port est donc défini ici et <strong>implémenté par le module menu</strong> (inversion de dépendance, ADR 0138),
 * sans cycle entre modules. Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne. Rend les recettes dans
 * l'ordre du menu ; vide si aucun cycle approuvé ne sert ce repas ce jour-là.
 */
public interface MetsOfferts {

    List<UUID> offerts(LocataireId locataire, Repas repas);

    /** Site, jour et type de repas. */
    record Repas(UUID site, LocalDate jour, UUID typeRepas) {

        public Repas {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(typeRepas, "typeRepas");
        }
    }
}
