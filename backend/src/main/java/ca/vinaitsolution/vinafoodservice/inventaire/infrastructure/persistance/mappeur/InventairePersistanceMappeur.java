package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.MouvementInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.PriseInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.RetraitCongelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CongelationId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Emplacement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.EtatPrise;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MotifId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ProduitCongele;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeProduitCongele;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.CongelationJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.ImputationLotJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.LigneComptageJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.LotJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.MouvementJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.PriseJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.RetraitCongelationJpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Domaine ⇄ entités JPA de l'inventaire (ADR 0009, 0189) : les entités ne connaissent que des types simples ; la conversion, et elle
 * seule, connaît le domaine. Les lectures de listes passent par des projections et n'y viennent pas (ADR 0003).
 */
public final class InventairePersistanceMappeur {

    private InventairePersistanceMappeur() {
    }

    /** Mouvement valorisé → ligne du journal : quantité signée dans l'unité principale, coût et valeur figés (ADR 0103, 0124). */
    public static MouvementJpa entite(MouvementInventaire mouvement) {
        DemandeMouvement demande = mouvement.demande();
        Ecriture ecriture = mouvement.ecriture();
        Optional<Motif> motif = demande.justification().motif();
        Optional<OrigineMouvement> origine = demande.justification().origine();
        MouvementJpa.Ligne ligne = new MouvementJpa.Ligne(ecriture.site().valeur(), demande.denree().valeur(), demande.nature().name(),
                demande.quantite(), demande.unite().valeur(),
                new MouvementJpa.Valorisation(mouvement.valorisation().coutUnitaire(), mouvement.valorisation().valeur()));
        MouvementJpa.Justification justification = new MouvementJpa.Justification(motif.map(Motif::motif).map(MotifId::valeur).orElse(null),
                motif.flatMap(Motif::commentaire).orElse(null), origine.map(OrigineMouvement::type).map(Enum::name).orElse(null),
                origine.map(OrigineMouvement::id).orElse(null));
        return new MouvementJpa(new MouvementJpa.Cle(ecriture.locataire().valeur(), mouvement.id().valeur()), ligne, justification,
                new MouvementJpa.Acte(ecriture.auteur().sujet(), ecriture.le()));
    }

    /** Lot créé → ligne à insérer. */
    public static LotJpa entite(Lot lot) {
        Ecriture creation = lot.creation();
        CaracteristiquesLot caracteristiques = lot.caracteristiques();
        return new LotJpa(new LotJpa.Cle(creation.locataire().valeur(), lot.id().valeur()),
                new LotJpa.Denree(creation.site().valeur(), lot.denree().valeur(), lot.unite().valeur()),
                new LotJpa.Caracteristiques(caracteristiques.numero().orElse(null), caracteristiques.peremption().orElse(null),
                        caracteristiques.lieu().map(LieuId::valeur).orElse(null), lot.congeleLe().orElse(null),
                        lot.parent().map(LotId::valeur).orElse(null)),
                new LotJpa.Creation(creation.auteur().sujet(), creation.le()));
    }

    /** Ligne relue → le lot du domaine, tel qu'il a été écrit. */
    public static Lot lot(LotJpa ligne) {
        LotJpa.Denree denree = ligne.denree();
        LotJpa.Caracteristiques caracteristiques = ligne.caracteristiques();
        Ecriture creation = new Ecriture(new LocataireId(ligne.cle().locataireId()), new SiteId(denree.siteId()),
                new Acteur(ligne.creation().par()), ligne.creation().le());
        return new Lot(new LotId(ligne.cle().id()), creation, new DenreeId(denree.denreeId()), new UniteId(denree.uniteId()),
                new CaracteristiquesLot(Optional.ofNullable(caracteristiques.peremption()), Optional.ofNullable(caracteristiques.numero()),
                        Optional.ofNullable(caracteristiques.lieuId()).map(LieuId::new)),
                Optional.ofNullable(caracteristiques.congeleLe()), Optional.ofNullable(caracteristiques.parentId()).map(LotId::new));
    }

    /** Imputation d'un lot → ligne à insérer, sous l'identifiant technique donné. */
    public static ImputationLotJpa entite(UUID id, Ecriture ecriture, ImputationLot imputation) {
        return new ImputationLotJpa(new ImputationLotJpa.Cle(ecriture.locataire().valeur(), id),
                new ImputationLotJpa.Imputation(imputation.lot().valeur(), imputation.quantite(), imputation.raison().name(),
                        imputation.mouvement().map(MouvementId::valeur).orElse(null)),
                new ImputationLotJpa.Acte(ecriture.auteur().sujet(), ecriture.le()));
    }

    /** Inscription au congélateur → ligne à insérer. */
    public static CongelationJpa entite(Congelation congelation) {
        Ecriture ecriture = congelation.ecriture();
        ProduitCongele produit = congelation.produit();
        Congelation.Conservation conservation = congelation.conservation();
        Emplacement emplacement = congelation.emplacement();
        return new CongelationJpa(new CongelationJpa.Cle(ecriture.locataire().valeur(), congelation.id().valeur()),
                new CongelationJpa.Ecriture(ecriture.site().valeur(), new CongelationJpa.Emplacement(emplacement.lieu().valeur(),
                        emplacement.nomLieu(), emplacement.precision().orElse(null)), ecriture.auteur().sujet(), ecriture.le()),
                new CongelationJpa.Produit(produit.type().name(), produit.nom(), produit.denree().map(DenreeId::valeur).orElse(null),
                        produit.lot().map(LotId::valeur).orElse(null), produit.surplus().map(SurplusId::valeur).orElse(null)),
                new CongelationJpa.Conservation(congelation.quantite().valeur(),
                        congelation.quantite().unite().map(UniteId::valeur).orElse(null), conservation.congeleLe(),
                        conservation.duree().valeur(), conservation.dureeConservation().periode().toString(),
                        congelation.utiliserAuPlusTard()));
    }

    /** Ligne relue → l'inscription du domaine, telle qu'elle a été écrite. */
    public static Congelation congelation(CongelationJpa ligne) {
        CongelationJpa.Ecriture ecriture = ligne.ecriture();
        CongelationJpa.Produit produit = ligne.produit();
        CongelationJpa.Conservation conservation = ligne.conservation();
        CongelationJpa.Emplacement emplacement = ecriture.emplacement();
        Ecriture inscription = new Ecriture(new LocataireId(ligne.cle().locataireId()), new SiteId(ecriture.siteId()),
                new Acteur(ecriture.auteur()), ecriture.le());
        ProduitCongele produitCongele = new ProduitCongele(TypeProduitCongele.valueOf(produit.type()), produit.nom(),
                Optional.ofNullable(produit.denreeId()).map(DenreeId::new), Optional.ofNullable(produit.lotId()).map(LotId::new),
                Optional.ofNullable(produit.surplusId()).map(SurplusId::new));
        Congelation.Conservation conserve = new Congelation.Conservation(conservation.congeleLe(), new DureeId(conservation.dureeId()),
                DureeConservation.lire(conservation.dureeCode()).orElseThrow());
        return new Congelation(new CongelationId(ligne.cle().id()), inscription, produitCongele,
                new Congelation.Quantite(conservation.quantite(), Optional.ofNullable(conservation.uniteId()).map(UniteId::new)), conserve,
                new Emplacement(new LieuId(emplacement.lieuId()), emplacement.nomLieu(), Optional.ofNullable(emplacement.precision())));
    }

    /** Retrait d'une inscription → ligne à insérer. */
    public static RetraitCongelationJpa entite(RetraitCongelation retrait) {
        Ecriture ecriture = retrait.ecriture();
        return new RetraitCongelationJpa(new RetraitCongelationJpa.Cle(ecriture.locataire().valeur(), retrait.id()),
                retrait.congelation().valeur(), retrait.quantite(), new RetraitCongelationJpa.Acte(ecriture.auteur().sujet(), ecriture.le()));
    }

    /** Prise commencée → en-tête à insérer, en cours et sans fin. */
    public static PriseJpa entite(PriseInventaire prise) {
        PriseInventaire.Entete entete = prise.entete();
        return new PriseJpa(new PriseJpa.Cle(prise.locataire().valeur(), prise.id().valeur()), new PriseJpa.Entete(entete.site().valeur(),
                entete.periodicite().valeur(), entete.commenceePar().sujet(), entete.commenceeLe()), EtatPrise.EN_COURS.name());
    }

    /** Prise commencée → ses lignes à compter : ni quantité, ni compte, ni écart. */
    public static List<LigneComptageJpa> lignes(PriseInventaire prise) {
        return prise.lignes().keySet().stream()
                .map(denree -> new LigneComptageJpa(new LigneComptageJpa.Cle(prise.locataire().valeur(), prise.id().valeur(),
                        denree.valeur())))
                .toList();
    }
}
