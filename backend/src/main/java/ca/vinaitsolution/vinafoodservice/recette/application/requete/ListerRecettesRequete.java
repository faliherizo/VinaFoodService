package ca.vinaitsolution.vinafoodservice.recette.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatRecette;

import java.util.Optional;
import java.util.UUID;

/** Page du bottin : texte du nom, type de plat, allergène exclu, état (CA-11). */
public record ListerRecettesRequete(LocataireId locataire, Filtres filtres, Pagination pagination) {

    /** Filtres reçus, déjà lus. */
    public record Filtres(Optional<String> recherche, Optional<UUID> typePlat, Optional<UUID> allergeneExclu,
                          Optional<EtatRecette> etat) {
    }
}
