package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.sql;

/** Requêtes natives du module tarification ; paramètres nommés, toujours filtrées par tenant (RLS forcée en plus). */
public final class TarificationSql {

    /** Premiers paramètres du tenant (version lue 0) : sans effet si une autre écriture les a créés entre-temps (ADR 0040). */
    public static final String INSERTION_PARAMETRES = "INSERT INTO tarification.parametres_tarification (locataire_id, "
            + "seuil_variation, version, modifie_par, modifie_le) VALUES (:locataire, :seuil, :version, :par, :le) "
            + "ON CONFLICT (locataire_id) DO NOTHING";

    /** Écriture conditionnelle sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    public static final String MISE_A_JOUR_PARAMETRES = "UPDATE tarification.parametres_tarification SET seuil_variation = :seuil, "
            + "version = :version, modifie_par = :par, modifie_le = :le WHERE locataire_id = :locataire AND version = :versionLue";

    /**
     * Prix en vigueur d'articles à une date : pour chaque article, le dernier prix entré en vigueur au plus tard ce jour-là ; à date
     * égale, le dernier ajouté (rang attribué par la base). Index {@code prix_en_vigueur_ix}.
     */
    public static final String PRIX_EN_VIGUEUR = "SELECT DISTINCT ON (p.article_id) p.article_id, p.montant "
            + "FROM tarification.prix p WHERE p.locataire_id = :locataire AND p.article_id IN (:articles) "
            + "AND p.en_vigueur_le <= :jour ORDER BY p.article_id, p.en_vigueur_le DESC, p.rang DESC";

    private TarificationSql() {
    }
}
