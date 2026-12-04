package ca.vinaitsolution.vinafoodservice.identite.application.critere;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.Optional;

/**
 * Lecture d'une liste SCIM (RFC 7644 §3.4.2) : filtre d'égalité facultatif ({@code attribut eq "valeur"}), premier rang
 * ({@code startIndex}, à partir de 1) et nombre de ressources ({@code count}, 0 à {@value #NOMBRE_MAXIMUM}). Une page rendue porte le
 * premier rang dans {@code page} et le nombre demandé dans {@code taille}.
 */
public record CriteresScim(Optional<Egalite> filtre, int debut, int nombre) {

    public static final int NOMBRE_MAXIMUM = 100;
    public static final int DEBUT_MAXIMUM = 1_000_000;
    static final String TRANCHE_INVALIDE = "identite.scim.tranche-invalide";

    /** Filtre {@code attribut eq "valeur"} ; l'attribut est déjà vérifié par le point d'entrée. */
    public record Egalite(String attribut, String valeur) {

        public Egalite {
            Objects.requireNonNull(attribut, "attribut");
            Objects.requireNonNull(valeur, "valeur");
        }
    }

    public CriteresScim {
        Objects.requireNonNull(filtre, "filtre");
        if (debut < 1 || debut > DEBUT_MAXIMUM || nombre < 0 || nombre > NOMBRE_MAXIMUM) {
            throw ValidationEchouee.surLeChamp("startIndex", TRANCHE_INVALIDE);
        }
    }

    /** Décalage SQL du premier rang. */
    public int decalage() {
        return debut - 1;
    }
}
