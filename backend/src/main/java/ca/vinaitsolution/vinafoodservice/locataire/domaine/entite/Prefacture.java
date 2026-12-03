package ca.vinaitsolution.vinafoodservice.locataire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.PrefactureFigee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DetailPrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.EntetePrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.PrefactureId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TenantFacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.ValidationPrefacture;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Préfacture d'un tenant pour une période (MT-10 c). Invariants : un brouillon se recalcule ; une préfacture validée ne change
 * plus et ne se revalide pas.
 */
public final class Prefacture {

    private final EntetePrefacture entete;
    private DetailPrefacture detail;
    private Optional<ValidationPrefacture> validation;

    public Prefacture(EntetePrefacture entete, DetailPrefacture detail, Optional<ValidationPrefacture> validation) {
        this.entete = Objects.requireNonNull(entete, "entete");
        this.detail = Objects.requireNonNull(detail, "detail");
        this.validation = Objects.requireNonNull(validation, "validation");
    }

    public static Prefacture brouillon(EntetePrefacture entete, DetailPrefacture detail) {
        return new Prefacture(entete, detail, Optional.empty());
    }

    public void recalculer(DetailPrefacture nouveau) {
        exigerBrouillon();
        detail = Objects.requireNonNull(nouveau, "nouveau");
    }

    public void valider(String par, Instant le) {
        exigerBrouillon();
        validation = Optional.of(new ValidationPrefacture(par, le));
    }

    public boolean estValidee() {
        return validation.isPresent();
    }

    private void exigerBrouillon() {
        if (estValidee()) {
            throw new PrefactureFigee();
        }
    }

    public PrefactureId id() {
        return entete.id();
    }

    public Periode periode() {
        return entete.periode();
    }

    public TenantFacture tenant() {
        return entete.tenant();
    }

    public DetailPrefacture detail() {
        return detail;
    }

    public Optional<ValidationPrefacture> validation() {
        return validation;
    }
}
