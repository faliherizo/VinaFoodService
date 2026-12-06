package ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DelaiEcheance;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres de l'inventaire du tenant (ADR 0005) : seuil d'écart d'un compte, comptage à l'aveugle et délai d'échéance des lots et
 * des produits congelés (VF-12), versionnés (ADR 0040). Sans paramètres enregistrés, le tenant a ceux
 * {@linkplain #parDefaut(LocataireId) par défaut} : 10 %, à l'aveugle, 3 jours.
 */
public record ParametresInventaire(LocataireId locataire, SeuilEcart seuil, boolean estComptageAveugle, DelaiEcheance delaiEcheance,
                                   Revision revision) {

    public ParametresInventaire {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(seuil, "seuil");
        Objects.requireNonNull(delaiEcheance, "delaiEcheance");
        Objects.requireNonNull(revision, "revision");
    }

    public static ParametresInventaire parDefaut(LocataireId locataire) {
        return new ParametresInventaire(locataire, SeuilEcart.PAR_DEFAUT, true, DelaiEcheance.PAR_DEFAUT,
                new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Seuil et comptage remplacés, délai d'échéance gardé.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée
     */
    public ParametresInventaire remplacer(SeuilEcart nouveau, boolean comptageAveugle, Modification modification) {
        return remplacer(nouveau, comptageAveugle, delaiEcheance, modification);
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée */
    public ParametresInventaire remplacer(SeuilEcart nouveau, boolean comptageAveugle, DelaiEcheance delai, Modification modification) {
        return new ParametresInventaire(locataire, nouveau, comptageAveugle, delai, revision.succeder(modification));
    }
}
