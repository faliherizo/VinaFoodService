package ca.vinaitsolution.vinafoodservice.organisation.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.FermetureInvalide;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationFermee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CleInstallation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Implantation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeActivite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.ReglageSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeLieuId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Site du tenant (camp, résidence en territoire éloigné, cafétéria, cuisine centrale) ; « installation » dans le code. Aucun
 * n'est défini par le logiciel. Invariants : fermeture une seule fois et jamais avant l'ouverture ; aucun lieu de stockage ouvert
 * dans un site fermé ; un site fermé ne se modifie plus. Chaque modification et la fermeture font avancer sa révision
 * (verrou optimiste, ADR 0040).
 */
public final class Installation {

    private final InstallationId id;
    private final LocataireId locataire;
    private Description description;
    private Implantation implantation;
    private Revision revision;
    private Optional<TypeInstallationId> type = Optional.empty();

    public Installation(CleInstallation cle, Description description, Implantation implantation, Revision revision) {
        this.id = Objects.requireNonNull(cle, "cle").id();
        this.locataire = cle.locataire();
        this.description = Objects.requireNonNull(description, "description");
        this.implantation = Objects.requireNonNull(implantation, "implantation");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    /**
     * @throws InstallationFermee si le site est déjà fermé
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la modification a été
     *                                                                                    préparée sur une autre version
     */
    public void modifier(ReglageSite reglage, Modification modification) {
        if (periode().estFermee()) {
            throw new InstallationFermee();
        }
        Revision suivante = revision.succeder(modification);
        description = new Description(description.code(), reglage.nom());
        implantation = new Implantation(periode(), reglage.fuseau(), reglage.region(), reglage.capacite());
        revision = suivante;
    }

    public void fermer(LocalDate date, Modification modification) {
        if (periode().estFermee()) {
            throw new InstallationFermee();
        }
        if (date.isBefore(periode().activeDu())) {
            throw new FermetureInvalide();
        }
        revision = revision.succeder(modification);
        implantation = implantation.fermeeLe(date);
    }

    public LieuStockage ouvrirLieuStockage(LieuStockageId lieu, Description descriptionLieu, Optional<TypeLieuId> typeLieu) {
        if (periode().estFermee()) {
            throw new InstallationFermee();
        }
        return new LieuStockage(lieu, locataire, id, descriptionLieu, typeLieu);
    }

    /** Range le site dans un type du catalogue du tenant ; la vigueur du type est vérifiée par l'application. */
    public void classer(TypeInstallationId nouveauType) {
        type = Optional.of(nouveauType);
    }

    public InstallationId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Description description() {
        return description;
    }

    public Implantation implantation() {
        return implantation;
    }

    public Revision revision() {
        return revision;
    }

    public PeriodeActivite periode() {
        return implantation.periode();
    }

    public Optional<TypeInstallationId> type() {
        return type;
    }
}
