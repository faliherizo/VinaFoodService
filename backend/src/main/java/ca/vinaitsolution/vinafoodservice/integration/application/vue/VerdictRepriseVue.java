package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.List;
import java.util.Objects;

/**
 * Verdict qu'un module cible rend pour une ligne : à appliquer, déjà présente (la clé naturelle existe), appliquée, ou rejetée
 * avec ses erreurs. La clé naturelle (code de denrée, nom de recette…) désigne la ligne dans le rapport.
 */
public record VerdictRepriseVue(int numero, Statut statut, String cle, List<ErreurRepriseVue> erreurs) {

    /** Statut publié d'une ligne de reprise. */
    public enum Statut {
        A_APPLIQUER,
        INCHANGEE,
        APPLIQUEE,
        REJETEE
    }

    public VerdictRepriseVue {
        Objects.requireNonNull(statut, "statut");
        Objects.requireNonNull(cle, "cle");
        erreurs = List.copyOf(erreurs);
    }

    public static VerdictRepriseVue aAppliquer(int numero, String cle) {
        return new VerdictRepriseVue(numero, Statut.A_APPLIQUER, cle, List.of());
    }

    public static VerdictRepriseVue inchangee(int numero, String cle) {
        return new VerdictRepriseVue(numero, Statut.INCHANGEE, cle, List.of());
    }

    public static VerdictRepriseVue appliquee(int numero, String cle) {
        return new VerdictRepriseVue(numero, Statut.APPLIQUEE, cle, List.of());
    }

    public static VerdictRepriseVue rejetee(int numero, String cle, List<ErreurRepriseVue> erreurs) {
        return new VerdictRepriseVue(numero, Statut.REJETEE, cle, erreurs);
    }

    /** Verdict de la ligne d'après les erreurs collectées : rejetée s'il y en a, sinon {@code sinon}. */
    public static VerdictRepriseVue selon(int numero, String cle, List<ErreurRepriseVue> erreurs, Statut sinon) {
        return erreurs.isEmpty() ? new VerdictRepriseVue(numero, sinon, cle, List.of()) : rejetee(numero, cle, erreurs);
    }
}
