package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/** Remplacement des paramètres du contrôle des prix sur la version lue : tolérances (exigées) et seuil de double contrôle (absent : aucun). */
public record RemplacerParametresControleCommande(LocataireId locataire, VersionAgregat versionLue, Valeurs valeurs, Acteur auteur) {

    /** Tolérance en pourcentage, en dollars, et seuil de double contrôle. */
    public record Valeurs(Optional<BigDecimal> tolerancePourcentage, Optional<BigDecimal> toleranceMontant,
                          Optional<BigDecimal> seuilDoubleControle) {

        public Valeurs {
            Objects.requireNonNull(tolerancePourcentage, "tolerancePourcentage");
            Objects.requireNonNull(toleranceMontant, "toleranceMontant");
            Objects.requireNonNull(seuilDoubleControle, "seuilDoubleControle");
        }
    }
}
