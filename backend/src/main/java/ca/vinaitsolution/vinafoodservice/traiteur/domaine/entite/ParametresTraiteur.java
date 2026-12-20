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
 * Paramètres du service de traiteur du tenant (ADR 0005) : délai minimal entre la demande et le service, et canal d'avis au résident
 * par courriel (ADR 0171, désactivé par défaut) ; versionnés (ADR 0040). Sans paramètres enregistrés, le tenant a ceux
 * {@linkplain #parDefaut(LocataireId) par défaut}, à la version 0.
 */
public final class ParametresTraiteur {

    private final LocataireId locataire;
    private Reglages reglages;
    private Revision revision;

    /** Délai minimal et activation de l'avis au résident par courriel. */
    public record Reglages(DelaiMinimal delai, boolean estAvisCourrielActif) {

        public Reglages {
            Objects.requireNonNull(delai, "delai");
        }
    }

    public ParametresTraiteur(LocataireId locataire, Reglages reglages, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.reglages = Objects.requireNonNull(reglages, "reglages");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresTraiteur parDefaut(LocataireId locataire) {
        return new ParametresTraiteur(locataire, new Reglages(new DelaiMinimal(DelaiMinimal.PAR_DEFAUT), false),
                new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Remplace les réglages sur la version lue.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(Reglages nouveaux, Modification modification) {
        Objects.requireNonNull(nouveaux, "nouveaux");
        revision = revision.succeder(modification);
        reglages = nouveaux;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public DelaiMinimal delai() {
        return reglages.delai();
    }

    /** Le résident peut-il donner une adresse où être avisé (ADR 0171) ? */
    public boolean estAvisCourrielActif() {
        return reglages.estAvisCourrielActif();
    }

    public Reglages reglages() {
        return reglages;
    }

    public Revision revision() {
        return revision;
    }
}
