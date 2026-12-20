package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Ajout d'un taux de change, tel que reçu aux frontières : chaque valeur peut manquer, le domaine la juge. */
public record AjouterTauxChangeCommande(LocataireId locataire, Optional<String> devise, Optional<LocalDate> dateEffet,
                                        Optional<BigDecimal> taux, Acteur auteur) {

    public AjouterTauxChangeCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(devise, "devise");
        Objects.requireNonNull(dateEffet, "dateEffet");
        Objects.requireNonNull(taux, "taux");
        Objects.requireNonNull(auteur, "auteur");
    }
}
