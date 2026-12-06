package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.sql;

/** Écritures natives du module prevision ; paramètres nommés, toujours filtrées par tenant (RLS forcée en plus). */
public final class PrevisionSql {

    /**
     * Saisie d'une présence réelle (VF-16, CA-1) : la première saisie d'un repas insère, toute autre le corrige, y compris deux
     * premières saisies simultanées (resynchronisation de la tablette, ADR 0102) — jamais de violation d'unicité.
     */
    public static final String ENREGISTREMENT_PRESENCE = "INSERT INTO prevision.presence_reelle (locataire_id, id, site_id, jour, "
            + "type_repas_id, nombre, saisie_par, saisie_le) VALUES (:locataire, :id, :site, :jour, :type, :nombre, :par, :le) "
            + "ON CONFLICT (locataire_id, site_id, jour, type_repas_id) DO UPDATE SET nombre = EXCLUDED.nombre, "
            + "saisie_par = EXCLUDED.saisie_par, saisie_le = EXCLUDED.saisie_le";

    /** Premiers paramètres du tenant (version lue 0) : sans effet si une autre écriture les a créés entre-temps (ADR 0040). */
    public static final String INSERTION_PARAMETRES = "INSERT INTO prevision.parametres (locataire_id, strategie, fenetre_jours, "
            + "minimum_observations, version, modifie_par, modifie_le) VALUES (:locataire, :strategie, :fenetre, :minimum, :version, "
            + ":par, :le) ON CONFLICT (locataire_id) DO NOTHING";

    /** Écriture conditionnelle sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    public static final String MISE_A_JOUR_PARAMETRES = "UPDATE prevision.parametres SET strategie = :strategie, "
            + "fenetre_jours = :fenetre, minimum_observations = :minimum, version = :version, modifie_par = :par, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND version = :versionLue";

    /** Premiers paramètres de la popularité du tenant (version lue 0) : sans effet si une autre écriture les a créés (ADR 0040). */
    public static final String INSERTION_PARAMETRES_POPULARITE = "INSERT INTO prevision.parametres_popularite (locataire_id, strategie, "
            + "fenetre_jours, ecart_saison_jours, minimum_observations, version, modifie_par, modifie_le) VALUES (:locataire, "
            + ":strategie, :fenetre, :saison, :minimum, :version, :par, :le) ON CONFLICT (locataire_id) DO NOTHING";

    /** Écriture conditionnelle des paramètres de la popularité sur la version lue (ADR 0040). */
    public static final String MISE_A_JOUR_PARAMETRES_POPULARITE = "UPDATE prevision.parametres_popularite SET strategie = :strategie, "
            + "fenetre_jours = :fenetre, ecart_saison_jours = :saison, minimum_observations = :minimum, version = :version, "
            + "modifie_par = :par, modifie_le = :le WHERE locataire_id = :locataire AND version = :versionLue";

    /** Première écriture des paramètres des quantités recommandées (version 1), sans effet si une autre l'a devancée. */
    public static final String INSERTION_PARAMETRES_QUANTITES = "INSERT INTO prevision.parametres_quantites (locataire_id, strategie, "
            + "fenetre_jours, minimum_observations, deduire_surplus, version, modifie_par, modifie_le) VALUES (:locataire, :strategie, "
            + ":fenetre, :minimum, :deduire, :version, :par, :le) ON CONFLICT (locataire_id) DO NOTHING";

    /** Écriture conditionnelle des paramètres des quantités recommandées sur la version lue (ADR 0040). */
    public static final String MISE_A_JOUR_PARAMETRES_QUANTITES = "UPDATE prevision.parametres_quantites SET strategie = :strategie, "
            + "fenetre_jours = :fenetre, minimum_observations = :minimum, deduire_surplus = :deduire, version = :version, "
            + "modifie_par = :par, modifie_le = :le WHERE locataire_id = :locataire AND version = :versionLue";

    private PrevisionSql() {
    }
}
