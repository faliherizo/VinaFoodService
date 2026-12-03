package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.sql;

/** Écriture conditionnelle des paramètres d'annuaire (ADR 0040) : réussit seulement sur la version lue. */
public final class AnnuaireSql {

    public static final String CONFIGURATION = "UPDATE identite.parametres_annuaire SET est_actif = :actif, url = :url, "
            + "base_recherche = :base, attribut_identifiant = :attribut, base_groupes = :groupes, compte_service = :service, "
            + "certificat_autorite = :ac, version = :version, modifie_par = :auteur, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND version = :versionLue";

    private AnnuaireSql() {
    }
}
