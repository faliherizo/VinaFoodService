package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.sql;

/** Rôles attribués aux personnes du tenant (EF-62) : texte fixe, paramètres nommés, aucune concaténation de saisie. */
public final class RolesActeursSql {

    /** Nom de chaque rôle attribué à ces sujets, quelle que soit la portée ; un rôle attribué deux fois n'est rendu qu'une fois. */
    public static final String ROLES = "SELECT DISTINCT u.sujet, r.nom FROM identite.utilisateur u "
            + "JOIN identite.attribution a ON a.locataire_id = u.locataire_id AND a.utilisateur_id = u.id "
            + "JOIN identite.role r ON r.locataire_id = a.locataire_id AND r.id = a.role_id "
            + "WHERE u.locataire_id = :locataire AND u.sujet IN (:sujets) ORDER BY u.sujet, r.nom";

    private RolesActeursSql() {
    }
}
