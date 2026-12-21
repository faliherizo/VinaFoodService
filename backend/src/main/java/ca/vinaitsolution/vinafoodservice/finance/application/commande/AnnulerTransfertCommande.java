package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;

import java.util.Objects;
import java.util.Optional;

/** Annulation d'un transfert en transit (VF-58) par le site émetteur, ou son refus à l'arrivée par le bénéficiaire : motif exigé. */
public record AnnulerTransfertCommande(LocataireId locataire, TransfertId transfert, Optional<String> motif, VersionAgregat versionLue,
                                       Acteur auteur) {

    public AnnulerTransfertCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(transfert, "transfert");
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
    }
}
