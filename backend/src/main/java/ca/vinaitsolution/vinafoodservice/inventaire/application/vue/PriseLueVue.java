package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.EtatPrise;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Prise d'inventaire telle que lue : l'auteur est le sujet de la personne ; comptes des lignes. */
public record PriseLueVue(UUID id, UUID siteId, UUID periodiciteId, EtatPrise etat, String commenceePar, Instant commenceeLe,
                          Optional<Instant> termineeLe, Decompte decompte) {

    /** Lignes comptées, à compter (toutes), à confirmer. */
    public record Decompte(long comptees, long aCompter, long aConfirmer) {
    }
}
