package ca.vinaitsolution.vinafoodservice.organisation.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.FermetureInvalide;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationFermee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeActivite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UniteId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Installation du tenant (hôpital, CHSLD, MDAA…). Aucune n'est définie par le logiciel (C-09). Invariants : fermeture une
 * seule fois et jamais avant l'ouverture ; aucune unité ouverte dans une installation fermée.
 */
public final class Installation {

    private final InstallationId id;
    private final LocataireId locataire;
    private final Description description;
    private PeriodeActivite periode;
    private Optional<TypeInstallationId> type = Optional.empty();

    public Installation(InstallationId id, LocataireId locataire, Description description, PeriodeActivite periode) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.description = Objects.requireNonNull(description, "description");
        this.periode = Objects.requireNonNull(periode, "periode");
    }

    public void fermer(LocalDate date) {
        if (periode.estFermee()) {
            throw new InstallationFermee();
        }
        if (date.isBefore(periode.activeDu())) {
            throw new FermetureInvalide();
        }
        periode = new PeriodeActivite(periode.activeDu(), Optional.of(date));
    }

    public Unite ouvrirUnite(UniteId unite, Description descriptionUnite) {
        if (periode.estFermee()) {
            throw new InstallationFermee();
        }
        return new Unite(unite, locataire, id, descriptionUnite);
    }

    /** Range l'installation dans un type du catalogue du tenant ; la vigueur du type est vérifiée par l'application. */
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

    public PeriodeActivite periode() {
        return periode;
    }

    public Optional<TypeInstallationId> type() {
        return type;
    }
}
