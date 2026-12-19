package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.sql;

/** Écritures paramétrées du module synchronisation (aucune concaténation de valeur). */
public final class SynchronisationSql {

    /** Première écriture des paramètres du tenant (version 0 lue) : sans effet si une autre l'a précédée. */
    public static final String INSERTION_PARAMETRES = "INSERT INTO synchronisation.parametres (locataire_id, duree_hors_ligne_heures, "
            + "version, modifie_par, modifie_le) VALUES (:locataire, :duree, :version, :par, :le) ON CONFLICT (locataire_id) DO NOTHING";

    /** Écriture conditionnelle sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    public static final String MISE_A_JOUR_PARAMETRES = "UPDATE synchronisation.parametres SET duree_hors_ligne_heures = :duree, "
            + "version = :version, modifie_par = :par, modifie_le = :le WHERE locataire_id = :locataire AND version = :versionLue";

    private SynchronisationSql() {
    }
}
