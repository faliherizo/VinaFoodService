package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;


import java.util.Objects;
import java.util.Optional;

/**
 * Preuve fraîche exigée pour un geste sensible depuis une session ouverte (ASVS V2.5 / V3.7.1, ADR 0045) : le mot de passe ressaisi,
 * vérifié par la méthode de la session (compte local ou annuaire), et l'adresse source de la demande. Jamais dans {@code toString()}.
 */
public record Reauthentification(MethodeAuthentification methode, MotDePasse motDePasse, Optional<AdresseReseau> origine) {

    public Reauthentification {
        Objects.requireNonNull(methode, "methode");
        Objects.requireNonNull(motDePasse, "motDePasse");
        Objects.requireNonNull(origine, "origine");
    }

    @Override
    public String toString() {
        return "Reauthentification[methode=" + methode + ", motDePasse=***]";
    }
}
