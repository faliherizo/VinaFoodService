package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.sql;

/** Écritures natives de {@code recette.photo} (ADR 0117, ADR 0040). */
public final class PhotoSql {

    /** Ajout au rang attribué par l'album : sans effet si un ajout concurrent a déjà pris ce rang. */
    public static final String INSERTION = "INSERT INTO recette.photo (locataire_id, id, recette_id, rang, texte_remplacement, "
            + "type_media, largeur, hauteur, octets, version, ajoutee_par, ajoutee_le, modifie_par, modifie_le) "
            + "VALUES (:locataire, :id, :recette, :rang, :texte, :type, :largeur, :hauteur, :octets, :version, :par, :le, :par, :le) "
            + "ON CONFLICT (locataire_id, recette_id, rang) DO NOTHING";

    /** Texte écrit sur la version lue : 0 ligne si une autre écriture l'a dépassée. */
    public static final String MISE_A_JOUR_TEXTE = "UPDATE recette.photo SET texte_remplacement = :texte, version = :version, "
            + "modifie_par = :par, modifie_le = :le WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    public static final String RETRAIT = "DELETE FROM recette.photo WHERE locataire_id = :locataire AND id = :id";

    public static final String RECETTE_EXISTE = "SELECT EXISTS (SELECT 1 FROM recette.recette WHERE locataire_id = :locataire "
            + "AND id = :recette)";

    private PhotoSql() {
    }
}
