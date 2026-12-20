package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Remplacement des paramètres du contrôle des prix sur la version lue : tolérances (exigées), seuil de double contrôle (absent : aucun) et
 * qui répond aux demandes émises (absent : l'un et l'autre, ADR 0174).
 */
public record RemplacerParametresControleCommande(LocataireId locataire, VersionAgregat versionLue, Valeurs valeurs, Acteur auteur) {

    /** Tolérance en pourcentage, en dollars, seuil de double contrôle et canaux de réponse admis. */
    public record Valeurs(Optional<BigDecimal> tolerancePourcentage, Optional<BigDecimal> toleranceMontant,
                          Optional<BigDecimal> seuilDoubleControle, Optional<String> reponseDemandes) {

        public Valeurs {
            Objects.requireNonNull(tolerancePourcentage, "tolerancePourcentage");
            Objects.requireNonNull(toleranceMontant, "toleranceMontant");
            Objects.requireNonNull(seuilDoubleControle, "seuilDoubleControle");
            Objects.requireNonNull(reponseDemandes, "reponseDemandes");
        }
    }
}
