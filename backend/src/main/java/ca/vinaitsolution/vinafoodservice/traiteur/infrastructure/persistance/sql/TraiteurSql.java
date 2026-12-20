package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.sql;

/**
 * Écritures natives du service de traiteur, à paramètres nommés seulement (aucune concaténation de saisie) ; un paramètre qui peut
 * être nul est typé par {@code CAST}, la base ne pouvant pas déduire le type d'un nul.
 */
public final class TraiteurSql {

    /** Dépôt d'une demande, à la version 0. */
    public static final String INSERTION_DEMANDE = "INSERT INTO traiteur.demande (locataire_id, id, site_id, demandeur, "
            + "type_traiteur_id, jour, heure, personnes, lieu, restrictions, remarques, etat, message, cout_estime, cout_partiel, "
            + "version, demandee_le, courriel_avis) VALUES (:locataire, :id, :site, :demandeur, :type, :jour, :heure, :personnes, "
            + ":lieu, :restrictions, :remarques, :etat, :message, CAST(:cout AS NUMERIC), CAST(:partiel AS BOOLEAN), :version, :le, "
            + "CAST(:courriel AS VARCHAR))";

    /** Écriture conditionnelle sur la version chargée (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    public static final String MISE_A_JOUR_DEMANDE = "UPDATE traiteur.demande SET type_traiteur_id = :type, jour = :jour, "
            + "heure = :heure, personnes = :personnes, lieu = :lieu, restrictions = :restrictions, remarques = :remarques, "
            + "etat = :etat, message = :message, cout_estime = CAST(:cout AS NUMERIC), cout_partiel = CAST(:partiel AS BOOLEAN), "
            + "version = :version, courriel_avis = CAST(:courriel AS VARCHAR) "
            + "WHERE locataire_id = :locataire AND id = :id AND version = :versionChargee";

    /** Étape du journal, en ajout seul. */
    public static final String INSERTION_ETAPE = "INSERT INTO traiteur.etape (locataire_id, id, demande_id, rang, etat, par, le, "
            + "message) VALUES (:locataire, :id, :demande, :rang, :etat, :par, :le, :message)";

    /** Article de la proposition, écrit une fois (l'unicité du rang refuse une seconde écriture). */
    public static final String INSERTION_ARTICLE = "INSERT INTO traiteur.article_propose (locataire_id, id, demande_id, rang, "
            + "nature, objet_id, nom, quantite, unite_id) VALUES (:locataire, :id, :demande, :rang, :nature, :objet, :nom, "
            + ":quantite, CAST(:unite AS UUID))";

    /** Premiers paramètres du tenant (version 0 lue) : sans effet si la ligne existe déjà. */
    public static final String INSERTION_PARAMETRES = "INSERT INTO traiteur.parametres (locataire_id, delai_minimal_heures, "
            + "avis_courriel_resident, version, modifie_par, modifie_le) VALUES (:locataire, :delai, :avis, :version, :par, :le) "
            + "ON CONFLICT (locataire_id) DO NOTHING";

    /** Écriture conditionnelle sur la version lue (ADR 0040). */
    public static final String MISE_A_JOUR_PARAMETRES = "UPDATE traiteur.parametres SET delai_minimal_heures = :delai, "
            + "avis_courriel_resident = :avis, version = :version, modifie_par = :par, modifie_le = :le WHERE locataire_id = :locataire AND version = :versionLue";

    private TraiteurSql() {
    }
}
