package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CanalRepondant;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FacteursEcart;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseDemandes;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilDoubleControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourcePrixConvenu;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Lignes natives du contrôle des prix → agrégats du domaine (colonnes dans l'ordre des requêtes de {@code ControlePrixSql}). */
public final class ControlePrixPersistanceMappeur {

    private ControlePrixPersistanceMappeur() {
    }

    /** En-tête d'une facture ({@code COLONNES_FACTURE}) et ses lignes ({@code LIGNES_FACTURES}, sans la colonne de la facture). */
    public static FactureFournisseur facture(LocataireId locataire, Object[] colonnes, List<Object[]> lignes) {
        FactureFournisseur.Entete entete = new FactureFournisseur.Entete(new FactureFournisseur.Emission(
                new NumeroFacture((String) colonnes[1]), (LocalDate) colonnes[2]), new FournisseurId((UUID) colonnes[3]),
                (String) colonnes[4], new SiteId((UUID) colonnes[5]), new CommandeRattachee((UUID) colonnes[6], (String) colonnes[7]),
                new Devise((String) colonnes[8]));
        TauxApplique taux = new TauxApplique(entete.devise(), new Devise((String) colonnes[11]), (LocalDate) colonnes[13],
                (BigDecimal) colonnes[12]);
        return new FactureFournisseur(new FactureId((UUID) colonnes[0]), locataire, entete, lignes.stream()
                .map(ligne -> new LigneFacture(new DenreeId((UUID) ligne[2]), (String) ligne[3], (BigDecimal) ligne[4], (BigDecimal) ligne[5]))
                .toList(), new Acte(new Acteur((String) colonnes[9]), (Instant) colonnes[10]), taux);
    }

    /** Demande ({@code COLONNES_DEMANDE}) et ses lignes ({@code LIGNES_AJUSTEMENT}). */
    public static DemandeAjustement demande(LocataireId locataire, Object[] colonnes, List<Object[]> lignes) {
        NatureAjustement nature = NatureAjustement.valueOf((String) colonnes[2]);
        DemandeAjustement.Entete entete = new DemandeAjustement.Entete(new NumeroAjustement((String) colonnes[1]), nature,
                new DemandeAjustement.Origine(new FactureId((UUID) colonnes[3]), new FournisseurId((UUID) colonnes[4]),
                        new SiteId((UUID) colonnes[5])), new Devise((String) colonnes[6]));
        DemandeAjustement.Contenu contenu = new DemandeAjustement.Contenu(lignes.stream().map(ControlePrixPersistanceMappeur::ligne)
                .toList(), new Justification((String) colonnes[7]), acte(colonnes, 10).orElseThrow());
        EtatAjustement etat = EtatAjustement.valueOf((String) colonnes[8]);
        Revision revision = new Revision(new VersionAgregat(((Number) colonnes[9]).longValue()),
                Optional.of(new Acteur((String) colonnes[12])), (Instant) colonnes[13]);
        Optional<ReponseFournisseur> reponse = acte(colonnes, 16).map(acte -> new ReponseFournisseur(acte, colonnes[18] == null,
                Optional.ofNullable((String) colonnes[18]).map(Justification::new), CanalRepondant.valueOf((String) colonnes[24])));
        return new DemandeAjustement(new DemandeAjustement.Identite(new DemandeId((UUID) colonnes[0]), locataire), entete, contenu,
                new DemandeAjustement.Suivi(etat, revision, acte(colonnes, 14), reponse, acte(colonnes, 19)));
    }

    private static Optional<Acte> acte(Object[] colonnes, int par) {
        return Optional.ofNullable((String) colonnes[par]).map(sujet -> new Acte(new Acteur(sujet), (Instant) colonnes[par + 1]));
    }

    private static LigneAjustement ligne(Object[] ligne) {
        FacteursEcart facteurs = new FacteursEcart(new FacteursEcart.Prix((BigDecimal) ligne[3],
                SourcePrixConvenu.valueOf((String) ligne[4]), (BigDecimal) ligne[5]),
                new FacteursEcart.Quantites((BigDecimal) ligne[6], (BigDecimal) ligne[7]), (BigDecimal) ligne[8], (BigDecimal) ligne[9]);
        return new LigneAjustement(new DenreeId((UUID) ligne[0]), (String) ligne[1], (BigDecimal) ligne[2], facteurs);
    }

    /** Paramètres du contrôle ({@code PARAMETRES}). */
    public static ParametresControle parametres(LocataireId locataire, Object[] colonnes) {
        return new ParametresControle(locataire, new ParametresControle.Reglages(new ToleranceEcart((BigDecimal) colonnes[0],
                (BigDecimal) colonnes[1]), new SeuilDoubleControle(Optional.ofNullable((BigDecimal) colonnes[2])),
                ReponseDemandes.valueOf((String) colonnes[6])), new Revision(new VersionAgregat(((Number) colonnes[3]).longValue()), Optional.of(new Acteur((String) colonnes[4])),
                        (Instant) colonnes[5]));
    }
}
