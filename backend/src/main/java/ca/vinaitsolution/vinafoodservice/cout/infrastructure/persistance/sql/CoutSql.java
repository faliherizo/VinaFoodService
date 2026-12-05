package ca.vinaitsolution.vinafoodservice.cout.infrastructure.persistance.sql;

/** Écritures natives paramétrées du module coût (aucune concaténation de valeur). */
public final class CoutSql {

    /** Premières bornes d'un type de plat : sans effet si une écriture concurrente les a déjà insérées (ADR 0040). */
    public static final String INSERTION_BORNES = "INSERT INTO cout.bornes_intervalle (locataire_id, type_plat_id, borne_basse, "
            + "borne_haute, version, modifie_par, modifie_le) VALUES (:locataire, :typePlat, :basse, :haute, :version, :par, :le) "
            + "ON CONFLICT (locataire_id, type_plat_id) DO NOTHING";

    /** Écriture conditionnelle sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    public static final String MISE_A_JOUR_BORNES = "UPDATE cout.bornes_intervalle SET borne_basse = :basse, borne_haute = :haute, "
            + "version = :version, modifie_par = :par, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND type_plat_id = :typePlat AND version = :versionLue";

    private CoutSql() {
    }
}
