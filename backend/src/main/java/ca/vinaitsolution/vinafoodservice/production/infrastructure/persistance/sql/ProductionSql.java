package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.sql;

/** Écritures natives du module production ; paramètres nommés, toujours filtrées par tenant (RLS forcée en plus). */
public final class ProductionSql {

    /**
     * Saisie d'une production : la première saisie d'un mets à un repas insère, toute autre le corrige, y compris deux premières
     * saisies simultanées (resynchronisation de la tablette, ADR 0102) — jamais de violation d'unicité.
     */
    public static final String ENREGISTREMENT_PRODUCTION = "INSERT INTO production.production (locataire_id, id, site_id, jour, "
            + "type_repas_id, recette_id, nom_mets, planifiee, produite, servie, motif_ecart, saisie_par, saisie_le) VALUES "
            + "(:locataire, :id, :site, :jour, :type, :recette, :nom, :planifiee, :produite, :servie, :motif, :par, :le) "
            + "ON CONFLICT (locataire_id, site_id, jour, type_repas_id, recette_id) DO UPDATE SET nom_mets = EXCLUDED.nom_mets, "
            + "planifiee = EXCLUDED.planifiee, produite = EXCLUDED.produite, servie = EXCLUDED.servie, "
            + "motif_ecart = EXCLUDED.motif_ecart, saisie_par = EXCLUDED.saisie_par, saisie_le = EXCLUDED.saisie_le";

    /** Premiers paramètres du tenant (version lue 0) : sans effet si une autre écriture les a créés entre-temps (ADR 0040). */
    public static final String INSERTION_PARAMETRES = "INSERT INTO production.parametres (locataire_id, seuil_ecart, "
            + "duree_conservation, version, modifie_par, modifie_le) VALUES (:locataire, :seuil, :duree, :version, :par, :le) "
            + "ON CONFLICT (locataire_id) DO NOTHING";

    /** Écriture conditionnelle sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    public static final String MISE_A_JOUR_PARAMETRES = "UPDATE production.parametres SET seuil_ecart = :seuil, "
            + "duree_conservation = :duree, version = :version, modifie_par = :par, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND version = :versionLue";

    private ProductionSql() {
    }
}
