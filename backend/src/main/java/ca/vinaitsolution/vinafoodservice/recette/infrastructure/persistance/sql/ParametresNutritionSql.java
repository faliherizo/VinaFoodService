package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.sql;

/** Écritures conditionnelles des paramètres de nutrition (ADR 0040) : paramètres nommés, jamais de concaténation de valeurs. */
public final class ParametresNutritionSql {

    public static final String INSERTION = "INSERT INTO recette.parametres_nutrition (locataire_id, unite_masse_id, version, "
            + "modifie_par, modifie_le) VALUES (:locataire, :unite, :version, :par, :le) ON CONFLICT (locataire_id) DO NOTHING";
    public static final String MISE_A_JOUR = "UPDATE recette.parametres_nutrition SET unite_masse_id = :unite, version = :version, "
            + "modifie_par = :par, modifie_le = :le WHERE locataire_id = :locataire AND version = :versionLue";

    private ParametresNutritionSql() {
    }
}
