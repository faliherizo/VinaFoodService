package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.PieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CanalRepondant;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FacteursEcart;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FormatPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NomPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PieceJointeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseDemandes;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilDoubleControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourcePrixConvenu;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.enregistrement.DemandeEnregistrement;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Tuples HQL du contrôle des prix → agrégats du domaine (colonnes dans l'ordre des projections des adaptateurs). */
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

    /** Demande lue ({@code COLONNES_DEMANDE}) et ses lignes ({@code LIGNES_AJUSTEMENT}). */
    public static DemandeAjustement demande(LocataireId locataire, DemandeEnregistrement lue, List<Object[]> lignes) {
        DemandeAjustement.Entete entete = new DemandeAjustement.Entete(new NumeroAjustement(lue.numero()),
                NatureAjustement.valueOf(lue.nature()), new DemandeAjustement.Origine(new FactureId(lue.factureId()),
                new FournisseurId(lue.fournisseurId()), new SiteId(lue.siteId())), new Devise(lue.devise()));
        DemandeAjustement.Contenu contenu = new DemandeAjustement.Contenu(lignes.stream().map(ControlePrixPersistanceMappeur::ligne)
                .toList(), new Justification(lue.motif()), acte(lue.prepareePar(), lue.prepareeLe()).orElseThrow());
        Revision revision = new Revision(new VersionAgregat(lue.version()), Optional.of(new Acteur(lue.modifiePar())), lue.modifieLe());
        Optional<ReponseFournisseur> reponse = acte(lue.reponsePar(), lue.reponseLe()).map(acte -> new ReponseFournisseur(acte,
                lue.motifRefus() == null, Optional.ofNullable(lue.motifRefus()).map(Justification::new),
                CanalRepondant.valueOf(lue.reponseCanal()), Optional.ofNullable(lue.reponseMontantAccepte())));
        return new DemandeAjustement(new DemandeAjustement.Identite(new DemandeId(lue.id()), locataire), entete, contenu,
                new DemandeAjustement.Suivi(EtatAjustement.valueOf(lue.etat()), revision, acte(lue.emisePar(), lue.emiseLe()), reponse,
                        acte(lue.regleePar(), lue.regleeLe())));
    }

    /** Acte d'une demande : absent tant que son auteur ne l'a pas posé. */
    private static Optional<Acte> acte(String par, Instant le) {
        return Optional.ofNullable(par).map(sujet -> new Acte(new Acteur(sujet), le));
    }

    /** Pièce jointe d'une demande (id, nom, type de média, taille, empreinte, déposée par, le). */
    public static PieceJointe piece(LocataireId locataire, DemandeId demande, Object[] colonnes) {
        return new PieceJointe(locataire, demande, new PieceJointeId((UUID) colonnes[0]), new PieceJointe.Fichier(
                new NomPieceJointe((String) colonnes[1]), FormatPieceJointe.parTypeMedia((String) colonnes[2]).orElseThrow(),
                ((Number) colonnes[3]).intValue(), colonnes[4].toString()), new PieceJointe.Depot(new Acteur((String) colonnes[5]),
                (Instant) colonnes[6]));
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
