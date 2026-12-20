package ca.vinaitsolution.vinafoodservice.traiteur.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Remplacement de la catégorie et des forfaits d'imputation du tenant, sur la version lue (ADR 0040, ADR 0176). */
public record RemplacerImputationTraiteurCommande(LocataireId locataire, VersionAgregat versionLue, Saisie saisie, Acteur auteur) {

    /** Catégorie saisie (code) et forfaits, tels que reçus : validés par le gestionnaire. */
    public record Saisie(String categorie, List<Forfait> forfaits) {

        public Saisie {
            forfaits = forfaits == null ? List.of() : List.copyOf(forfaits);
        }
    }

    /** Forfait saisi : type de service et montant par personne, l'un ou l'autre absent si la saisie est incomplète. */
    public record Forfait(UUID typeTraiteurId, BigDecimal montantParPersonne) {
    }

    public RemplacerImputationTraiteurCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(auteur, "auteur");
    }
}
