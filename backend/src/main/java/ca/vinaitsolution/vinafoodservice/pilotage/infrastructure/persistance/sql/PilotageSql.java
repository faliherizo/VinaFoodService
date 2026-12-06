package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.sql;

/** Écritures SQL paramétrées du module pilotage (texte fixe, aucune concaténation de saisie). */
public final class PilotageSql {

    /** Premiers paramètres du tenant (version 0 lue) : sans effet si une autre écriture a déjà inséré la ligne. */
    public static final String INSERTION_PARAMETRES = "INSERT INTO pilotage.parametres_alertes (locataire_id, version, modifie_par, "
            + "modifie_le) VALUES (:locataire, :version, :par, :le) ON CONFLICT (locataire_id) DO NOTHING";

    /** Paramètres remplacés sur la version lue : aucune ligne écrite si elle est dépassée. */
    public static final String MISE_A_JOUR_PARAMETRES = "UPDATE pilotage.parametres_alertes SET version = :version, modifie_par = :par, "
            + "modifie_le = :le WHERE locataire_id = :locataire AND version = :versionLue";

    public static final String EFFACEMENT_REGLAGES = "DELETE FROM pilotage.reglage_alerte WHERE locataire_id = :locataire";

    public static final String INSERTION_REGLAGE = "INSERT INTO pilotage.reglage_alerte (locataire_id, type, actif, seuil) "
            + "VALUES (:locataire, :type, :actif, :seuil)";

    public static final String EFFACEMENT_NIVEAUX = "DELETE FROM pilotage.niveau_critique WHERE locataire_id = :locataire";

    public static final String INSERTION_NIVEAU = "INSERT INTO pilotage.niveau_critique (locataire_id, id, denree_id, site_id, quantite) "
            + "VALUES (:locataire, gen_random_uuid(), :denree, CAST(:site AS uuid), :quantite)";

    private PilotageSql() {
    }
}
