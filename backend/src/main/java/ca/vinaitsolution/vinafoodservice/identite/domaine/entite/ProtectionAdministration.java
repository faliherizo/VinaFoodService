package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PreuveSecondFacteur;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;

/**
 * Protection des fonctions administratives du tenant (ENF-10, ADR 0111) : le second facteur peut y être exigé. Une fonction
 * administrative est une permission d'action {@code administrer} ; la preuve d'une session est {@code otp} ou {@code mfa}
 * ({@code amr}), ou la preuve propre au fournisseur fédéré du tenant ({@code amr} ou {@code acrs}).
 */
public record ProtectionAdministration(LocataireId locataire, boolean secondFacteurExige, PreuveSecondFacteur preuve) {

    static final String ACTION_ADMINISTRATIVE = ".administrer";
    /** Méthodes RFC 8176 reconnues partout : le second facteur de la plateforme (ADR 0045) et celui d'un fournisseur. */
    static final Set<String> METHODES_RECONNUES = Set.of("otp", "mfa");

    public ProtectionAdministration {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(preuve, "preuve");
    }

    /** Tenant qui n'a rien défini : le second facteur n'est pas exigé, la preuve attendue est {@code mfa}. */
    public static ProtectionAdministration parDefaut(LocataireId locataire) {
        return new ProtectionAdministration(locataire, false, PreuveSecondFacteur.PAR_DEFAUT);
    }

    public static boolean estAdministrative(String permission) {
        return permission.endsWith(ACTION_ADMINISTRATIVE);
    }

    /** La session de ces preuves porte-t-elle un second facteur reconnu ? */
    public boolean estProuvee(Collection<String> preuves) {
        return preuves.stream().anyMatch(valeur -> METHODES_RECONNUES.contains(valeur) || valeur.equals(preuve.valeur()));
    }

    /** Une session de ces preuves exerce-t-elle cette permission ? Seules les fonctions administratives sont protégées. */
    public boolean permet(String permission, Collection<String> preuves) {
        return !secondFacteurExige || !estAdministrative(permission) || estProuvee(preuves);
    }
}
