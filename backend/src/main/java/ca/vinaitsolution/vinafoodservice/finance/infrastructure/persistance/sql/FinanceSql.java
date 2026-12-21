package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql;

/** Requêtes natives et fragments JPQL du module finance : clauses fixes, paramètres toujours liés (jamais concaténés). */
public final class FinanceSql {

    public static final String INSERTION_TRANSFERT = "INSERT INTO finance.transfert (locataire_id, id, numero, nature, "
            + "site_emetteur_id, site_beneficiaire_id, type_charge_id, etat, version, envoye_par, envoye_le, modifie_par, modifie_le, "
            + "expedie_le) VALUES (:locataire, :id, :numero, :nature, :emetteur, :beneficiaire, :type, :etat, :version, :par, :le, "
            + ":par, :le, :expedieLe)";

    public static final String INSERTION_LIGNE = "INSERT INTO finance.ligne_transfert (locataire_id, transfert_id, rang, objet_id, "
            + "objet_nom, unite_id, quantite, cout_unitaire, valeur) VALUES (:locataire, :transfert, :rang, :objet, :nom, :unite, "
            + ":quantite, :cout, :valeur)";

    /** Suivi d'un transfert sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    public static final String MISE_A_JOUR_TRANSFERT = "UPDATE finance.transfert SET etat = :etat, version = :version, "
            + "modifie_par = :par, modifie_le = :le, decide_par = :decidePar, decide_le = :decideLe, motif_refus = :motifRefus, "
            + "expedie_le = :expedieLe, recu_par = :recuPar, recu_le = :recuLe, motif_ecart = :motifEcart, annule_par = :annulePar, "
            + "annule_le = :annuleLe, motif_annulation = :motifAnnulation "
            + "WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    /** Parts de lots d'une ligne (VF-58) : remplacées en entier à chaque écriture du suivi. */
    public static final String SUPPRESSION_LOTS = "DELETE FROM finance.lot_transfert WHERE locataire_id = :locataire "
            + "AND transfert_id = :transfert";

    public static final String INSERTION_LOT = "INSERT INTO finance.lot_transfert (locataire_id, transfert_id, rang, ordre, lot_id, "
            + "numero, peremption, congele_le, quantite) VALUES (:locataire, :transfert, :rang, :ordre, :lot, :numero, :peremption, "
            + ":congeleLe, :quantite)";

    /** Valorisation figée à l'expédition et quantité reçue d'une ligne. */
    public static final String MISE_A_JOUR_LIGNE = "UPDATE finance.ligne_transfert SET cout_unitaire = :cout, valeur = :valeur, "
            + "quantite_recue = :recue WHERE locataire_id = :locataire AND transfert_id = :transfert AND rang = :rang";

    public static final String INSERTION_CHARGE = "INSERT INTO finance.charge_interne (locataire_id, id, transfert_id, site_id, "
            + "site_origine_id, type_charge_id, montant, inscrite_par, inscrite_le) VALUES (:locataire, :id, :transfert, :site, "
            + ":origine, :type, :montant, :par, :le)";

    /** Réserve le rang suivant de l'année, sous le verrou de la ligne du compteur (appels simultanés sérialisés). */
    public static final String PROCHAIN_NUMERO = "INSERT INTO finance.compteur_transfert AS c (locataire_id, annee, dernier) "
            + "VALUES (:locataire, :annee, 1) ON CONFLICT (locataire_id, annee) DO UPDATE SET dernier = c.dernier + 1 RETURNING c.dernier";

    public static final String INSERTION_PARAMETRES = "INSERT INTO finance.parametres (locataire_id, seuil_approbation, devise_tenue, "
            + "version, modifie_par, modifie_le) VALUES (:locataire, :seuil, :devise, :version, :par, :le) ON CONFLICT (locataire_id) DO NOTHING";

    public static final String MISE_A_JOUR_PARAMETRES = "UPDATE finance.parametres SET seuil_approbation = :seuil, devise_tenue = :devise, "
            + "version = :version, modifie_par = :par, modifie_le = :le WHERE locataire_id = :locataire AND version = :versionLue";

    /** Liste des transferts d'un site : clause du sens choisie parmi les constantes, paramètres liés. */
    public static final String TRANSFERTS = "FROM TransfertJpa t WHERE t.locataireId = :locataire";
    public static final String SENS_ENVOYES = " AND t.siteEmetteurId = :site";
    public static final String SENS_RECUS = " AND t.siteBeneficiaireId = :site";
    public static final String SENS_A_APPROUVER = " AND t.siteEmetteurId = :site AND t.etat = 'A_APPROUVER'";
    public static final String ORDRE = " ORDER BY t.envoyeLe DESC, t.id ASC";

    private FinanceSql() {
    }
}
