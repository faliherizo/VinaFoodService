package ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DelaiMinimal;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres du service de traiteur du tenant (ADR 0005) : délai minimal entre la demande et le service ; versionnés (ADR 0040).
 * Sans paramètres enregistrés, le tenant a ceux {@linkplain #parDefaut(LocataireId) par défaut}, à la version 0.
 */
public final class ParametresTraiteur {

    private final LocataireId locataire;
    private DelaiMinimal delai;
    private Revision revision;

    public ParametresTraiteur(LocataireId locataire, DelaiMinimal delai, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.delai = Objects.requireNonNull(delai, "delai");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresTraiteur parDefaut(LocataireId locataire) {
        return new ParametresTraiteur(locataire, new DelaiMinimal(DelaiMinimal.PAR_DEFAUT),
                new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Remplace le délai sur la version lue.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(DelaiMinimal nouveau, Modification modification) {
        revision = revision.succeder(modification);
        delai = Objects.requireNonNull(nouveau, "nouveau");
    }

    public LocataireId locataire() {
        return locataire;
    }

    public DelaiMinimal delai() {
        return delai;
    }

    public Revision revision() {
        return revision;
    }
}
