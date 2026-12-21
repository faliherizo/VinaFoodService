package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql;

/**
 * Requêtes natives du contrôle des prix facturés (VF-21) : clauses fixes, paramètres toujours liés (jamais concaténés), filtres
 * facultatifs par drapeau ({@code :tous…}) plutôt que par assemblage de texte.
 */
public final class ControlePrixSql {

    public static final String INSERTION_FACTURE = "INSERT INTO finance.facture (locataire_id, id, numero, date_facture, fournisseur_id, "
            + "fournisseur_nom, site_id, commande_id, commande_numero, devise, saisie_par, saisie_le, devise_tenue, taux, taux_date_effet) "
            + "VALUES (:locataire, :id, :numero, :date, :fournisseur, :fournisseurNom, :site, :commande, :commandeNumero, :devise, :par, :le, "
            + ":deviseTenue, :taux, :tauxDate)";

    public static final String INSERTION_LIGNE_FACTURE = "INSERT INTO finance.ligne_facture (locataire_id, facture_id, rang, denree_id, "
            + "designation, quantite, prix, montant_tenue) VALUES (:locataire, :facture, :rang, :denree, :designation, :quantite, :prix, "
            + ":montantTenue)";

    private static final String COLONNES_FACTURE = "SELECT f.id, f.numero, f.date_facture, f.fournisseur_id, f.fournisseur_nom, f.site_id, "
            + "f.commande_id, f.commande_numero, f.devise, f.saisie_par, f.saisie_le, f.devise_tenue, f.taux, f.taux_date_effet "
            + "FROM finance.facture f WHERE f.locataire_id = :locataire ";

    public static final String FACTURE = COLONNES_FACTURE + "AND f.id = :id";

    public static final String FACTURE_PAR_NUMERO = "SELECT f.id FROM finance.facture f WHERE f.locataire_id = :locataire "
            + "AND f.fournisseur_id = :fournisseur AND f.numero = :numero";

    /** Factures d'une semaine (ou d'une période, VF-60), filtrées par fournisseur et par sites, une de plus que la borne pour détecter le débordement. */
    public static final String FACTURES_SEMAINE = COLONNES_FACTURE + "AND f.date_facture BETWEEN :du AND :au "
            + "AND (:tousFournisseurs OR f.fournisseur_id = :fournisseur) AND (:tousSites OR f.site_id IN (:sites)) "
            + "ORDER BY f.date_facture, f.fournisseur_nom, f.numero LIMIT :limite";

    public static final String LIGNES_FACTURES = "SELECT facture_id, rang, denree_id, designation, quantite, prix FROM finance.ligne_facture "
            + "WHERE locataire_id = :locataire AND facture_id IN (:factures) ORDER BY facture_id, rang";

    public static final String FOURNISSEURS_FACTURES = "SELECT DISTINCT ON (fournisseur_id) fournisseur_id, fournisseur_nom "
            + "FROM finance.facture WHERE locataire_id = :locataire ORDER BY fournisseur_id, saisie_le DESC LIMIT 200";

    public static final String INSERTION_DEMANDE = "INSERT INTO finance.demande_ajustement (locataire_id, id, numero, nature, facture_id, "
            + "fournisseur_id, site_id, devise, montant, motif, etat, version, preparee_par, preparee_le, modifie_par, modifie_le) "
            + "VALUES (:locataire, :id, :numero, :nature, :facture, :fournisseur, :site, :devise, :montant, :motif, :etat, :version, "
            + ":par, :le, :par, :le)";

    /** Ligne figée, en cours tant que sa demande n'est pas refusée : l'index unique partiel refuse une seconde ligne en cours. */
    public static final String INSERTION_LIGNE_AJUSTEMENT = "INSERT INTO finance.ligne_ajustement (locataire_id, demande_id, rang, denree_id, "
            + "designation, ecart, prix_convenu, source_prix, prix_facture, quantite_facturee, quantite_recue, ecart_prix, ecart_quantite, "
            + "facture_id, en_cours) VALUES (:locataire, :demande, :rang, :denree, :designation, :ecart, :prixConvenu, :source, :prixFacture, "
            + ":quantiteFacturee, :quantiteRecue, :ecartPrix, :ecartQuantite, :facture, true)";

    /** Une demande refusée libère ses lignes (ADR 0169). */
    public static final String LIBERATION_LIGNES = "UPDATE finance.ligne_ajustement SET en_cours = false "
            + "WHERE locataire_id = :locataire AND demande_id = :demande AND en_cours";

    /** Suivi d'une demande sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    public static final String MISE_A_JOUR_DEMANDE = "UPDATE finance.demande_ajustement SET etat = :etat, version = :version, "
            + "modifie_par = :par, modifie_le = :le, emise_par = :emisePar, emise_le = :emiseLe, reponse_par = :reponsePar, "
            + "reponse_le = :reponseLe, reponse_canal = :reponseCanal, motif_refus = :motifRefus, reglee_par = :regleePar, reglee_le = :regleeLe "
            + "WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    private static final String COLONNES_DEMANDE = "SELECT d.id, d.numero, d.nature, d.facture_id, d.fournisseur_id, d.site_id, d.devise, "
            + "d.motif, d.etat, d.version, d.preparee_par, d.preparee_le, d.modifie_par, d.modifie_le, d.emise_par, d.emise_le, "
            + "d.reponse_par, d.reponse_le, d.motif_refus, d.reglee_par, d.reglee_le, f.numero, f.fournisseur_nom, d.montant, d.reponse_canal "
            + "FROM finance.demande_ajustement d JOIN finance.facture f ON f.locataire_id = d.locataire_id AND f.id = d.facture_id "
            + "WHERE d.locataire_id = :locataire ";

    public static final String DEMANDE = COLONNES_DEMANDE + "AND d.id = :id";

    private static final String FILTRE_DEMANDES = "AND (:tousEtats OR d.etat = :etat) AND (:tousFournisseurs OR d.fournisseur_id = :fournisseur) "
            + "AND (:tousSites OR d.site_id IN (:sites)) AND (NOT :sansBrouillons OR d.etat <> 'BROUILLON') ";

    public static final String DEMANDES = COLONNES_DEMANDE + FILTRE_DEMANDES
            + "ORDER BY d.preparee_le DESC, d.numero LIMIT :taille OFFSET :decalage";

    public static final String NOMBRE_DEMANDES = "SELECT count(*) FROM finance.demande_ajustement d WHERE d.locataire_id = :locataire "
            + FILTRE_DEMANDES;

    public static final String LIGNES_AJUSTEMENT = "SELECT denree_id, designation, ecart, prix_convenu, source_prix, prix_facture, "
            + "quantite_facturee, quantite_recue, ecart_prix, ecart_quantite FROM finance.ligne_ajustement "
            + "WHERE locataire_id = :locataire AND demande_id = :demande ORDER BY rang";

    public static final String DENREES_DEMANDEES = "SELECT l.denree_id FROM finance.ligne_ajustement l JOIN finance.demande_ajustement d "
            + "ON d.locataire_id = l.locataire_id AND d.id = l.demande_id WHERE l.locataire_id = :locataire AND d.facture_id = :facture "
            + "AND d.etat <> 'REFUSEE'";

    public static final String LIGNES_DEMANDEES = "SELECT d.facture_id, l.denree_id, d.id, d.numero, d.nature, d.etat "
            + "FROM finance.ligne_ajustement l JOIN finance.demande_ajustement d ON d.locataire_id = l.locataire_id AND d.id = l.demande_id "
            + "WHERE l.locataire_id = :locataire AND d.facture_id IN (:factures) AND d.etat <> 'REFUSEE'";

    /** Réserve le rang suivant de l'année pour la nature, sous le verrou de la ligne du compteur (appels simultanés sérialisés). */
    public static final String PROCHAIN_NUMERO_DEMANDE = "INSERT INTO finance.compteur_demande AS c (locataire_id, nature, annee, dernier) "
            + "VALUES (:locataire, :nature, :annee, 1) ON CONFLICT (locataire_id, nature, annee) DO UPDATE SET dernier = c.dernier + 1 "
            + "RETURNING c.dernier";

    public static final String PARAMETRES = "SELECT tolerance_pourcentage, tolerance_montant, seuil_double_controle, version, modifie_par, "
            + "modifie_le, reponse_demandes FROM finance.parametres_controle WHERE locataire_id = :locataire";

    public static final String INSERTION_PARAMETRES = "INSERT INTO finance.parametres_controle (locataire_id, tolerance_pourcentage, "
            + "tolerance_montant, seuil_double_controle, version, modifie_par, modifie_le, reponse_demandes) VALUES (:locataire, :pourcentage, "
            + ":montant, :seuil, :version, :par, :le, :reponseDemandes) ON CONFLICT (locataire_id) DO NOTHING";

    public static final String MISE_A_JOUR_PARAMETRES = "UPDATE finance.parametres_controle SET tolerance_pourcentage = :pourcentage, "
            + "tolerance_montant = :montant, seuil_double_controle = :seuil, version = :version, modifie_par = :par, modifie_le = :le, "
            + "reponse_demandes = :reponseDemandes "
            + "WHERE locataire_id = :locataire AND version = :versionLue";

    private ControlePrixSql() {
    }
}
