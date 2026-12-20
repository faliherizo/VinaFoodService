package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.sql;

/** Requêtes natives paramétrées de l'imputation des services de traiteur (ADR 0176) ; aucune valeur n'est concaténée. */
public final class ImputationTraiteurSql {

    public static final String PARAMETRES = "SELECT categorie, version, modifie_par, modifie_le FROM traiteur.parametres_imputation "
            + "WHERE locataire_id = :locataire";

    public static final String FORFAITS = "SELECT type_traiteur_id, montant_par_personne FROM traiteur.forfait_type "
            + "WHERE locataire_id = :locataire ORDER BY montant_par_personne, type_traiteur_id";

    /** Première écriture (version lue 0) : sans effet si une autre l'a précédée. */
    public static final String INSERTION_PARAMETRES = "INSERT INTO traiteur.parametres_imputation (locataire_id, categorie, version, "
            + "modifie_par, modifie_le) VALUES (:locataire, :categorie, :version, :par, :le) ON CONFLICT (locataire_id) DO NOTHING";

    /** Écriture conditionnelle sur la version lue (ADR 0040). */
    public static final String MISE_A_JOUR_PARAMETRES = "UPDATE traiteur.parametres_imputation SET categorie = :categorie, "
            + "version = :version, modifie_par = :par, modifie_le = :le WHERE locataire_id = :locataire AND version = :versionLue";

    public static final String EFFACEMENT_FORFAITS = "DELETE FROM traiteur.forfait_type WHERE locataire_id = :locataire";

    public static final String INSERTION_FORFAIT = "INSERT INTO traiteur.forfait_type (locataire_id, id, type_traiteur_id, "
            + "montant_par_personne) VALUES (:locataire, gen_random_uuid(), :type, :montant)";

    /** Un service, une imputation : un second chiffrage de la même demande n'écrit rien. */
    public static final String INSERTION_COUT = "INSERT INTO traiteur.cout_service (locataire_id, id, site_id, valeur_sorties, "
            + "forfait_par_personne, personnes, montant, categorie, reference, etabli_le) VALUES (:locataire, :demande, :site, :sorties, "
            + ":forfait, :personnes, :montant, :categorie, :reference, :le) ON CONFLICT (locataire_id, id) DO NOTHING";

    public static final String COUT = "SELECT reference, categorie, etabli_le, valeur_sorties, forfait_par_personne, personnes, montant "
            + "FROM traiteur.cout_service WHERE locataire_id = :locataire AND id = :demande";

    private ImputationTraiteurSql() {
    }
}
