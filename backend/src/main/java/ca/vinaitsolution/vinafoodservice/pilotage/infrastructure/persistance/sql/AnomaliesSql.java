package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.sql;

/** Écritures SQL paramétrées des paramètres de la détection d'anomalies (texte fixe, aucune concaténation de saisie). */
public final class AnomaliesSql {

    /** Premiers paramètres du tenant (version 0 lue) : sans effet si une autre écriture a déjà inséré la ligne. */
    public static final String INSERTION_PARAMETRES = "INSERT INTO pilotage.parametres_anomalies (locataire_id, version, modifie_par, "
            + "modifie_le) VALUES (:locataire, :version, :par, :le) ON CONFLICT (locataire_id) DO NOTHING";

    /** Paramètres remplacés sur la version lue : aucune ligne écrite si elle est dépassée. */
    public static final String MISE_A_JOUR_PARAMETRES = "UPDATE pilotage.parametres_anomalies SET version = :version, "
            + "modifie_par = :par, modifie_le = :le WHERE locataire_id = :locataire AND version = :versionLue";

    public static final String EFFACEMENT_REGLAGES = "DELETE FROM pilotage.reglage_anomalie WHERE locataire_id = :locataire";

    public static final String INSERTION_REGLAGE = "INSERT INTO pilotage.reglage_anomalie (locataire_id, type, actif, seuil, fenetre) "
            + "VALUES (:locataire, :type, :actif, :seuil, :fenetre)";

    private AnomaliesSql() {
    }
}
