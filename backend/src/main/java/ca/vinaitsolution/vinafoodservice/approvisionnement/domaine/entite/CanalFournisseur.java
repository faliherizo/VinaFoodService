package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;

import java.util.Objects;
import java.util.Optional;

/**
 * Canal d'envoi des bons d'un fournisseur (EF-37, ADR 0122) : le portail toujours (le fournisseur rattaché lit ses bons) et, si le
 * tenant la donne, une adresse où l'avis d'un nouveau bon est envoyé par la boîte d'envoi. Version 0 : jamais réglé.
 */
public record CanalFournisseur(LocataireId locataire, FournisseurId fournisseur, Optional<AdresseCourriel> courriel, Revision revision) {

    public CanalFournisseur {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(courriel, "courriel");
        Objects.requireNonNull(revision, "revision");
    }

    /** Canal réglé sur la version lue : la version suivante, par cet auteur, à cet instant. */
    public static CanalFournisseur regler(LocataireId locataire, FournisseurId fournisseur, Optional<AdresseCourriel> courriel,
                                          Modification modification) {
        return new CanalFournisseur(locataire, fournisseur, courriel, new Revision(modification.versionLue().suivante(),
                Optional.of(modification.auteur()), modification.le()));
    }
}
