package ca.vinaitsolution.vinafoodservice.traiteur.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ArticleSaisiCommande;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Estimation, sans rien enregistrer, du coût d'une proposition au site et à la date du service. */
public record EstimerCoutRequete(LocataireId locataire, Optional<UUID> siteId, Optional<LocalDate> date,
                                 List<ArticleSaisiCommande> proposition) {

    public EstimerCoutRequete {
        proposition = proposition == null ? List.of() : List.copyOf(proposition);
    }
}
