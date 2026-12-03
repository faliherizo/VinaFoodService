package ca.vinaitsolution.vinafoodservice.locataire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireDejaActif;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireDejaSuspendu;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.MotifSuspension;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.ProfilLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.SujetAdministrateur;

import java.util.Objects;
import java.util.Optional;

/**
 * Tenant inscrit sur la plateforme (MT-01). Invariants : naît actif ; une suspension porte un motif ; on ne suspend pas un
 * tenant suspendu et on ne réactive pas un tenant actif. Ses données ne sont jamais touchées par ces transitions.
 */
public final class Locataire {

    private final LocataireId id;
    private final ProfilLocataire profil;
    private final SujetAdministrateur administrateurInitial;
    private Optional<MotifSuspension> suspension;

    public Locataire(LocataireId id, ProfilLocataire profil, SujetAdministrateur administrateurInitial,
                     Optional<MotifSuspension> suspension) {
        this.id = Objects.requireNonNull(id, "id");
        this.profil = Objects.requireNonNull(profil, "profil");
        this.administrateurInitial = Objects.requireNonNull(administrateurInitial, "administrateurInitial");
        this.suspension = Objects.requireNonNull(suspension, "suspension");
    }

    public static Locataire inscrire(LocataireId id, ProfilLocataire profil, SujetAdministrateur administrateurInitial) {
        return new Locataire(id, profil, administrateurInitial, Optional.empty());
    }

    public void suspendre(MotifSuspension motif) {
        if (suspension.isPresent()) {
            throw new LocataireDejaSuspendu();
        }
        suspension = Optional.of(motif);
    }

    public void reactiver() {
        if (suspension.isEmpty()) {
            throw new LocataireDejaActif();
        }
        suspension = Optional.empty();
    }

    public boolean estActif() {
        return suspension.isEmpty();
    }

    public LocataireId id() {
        return id;
    }

    public ProfilLocataire profil() {
        return profil;
    }

    public SujetAdministrateur administrateurInitial() {
        return administrateurInitial;
    }

    public Optional<MotifSuspension> suspension() {
        return suspension;
    }
}
