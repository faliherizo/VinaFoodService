package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.TransfertsInventaire.LotsDemandes;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.TransfertsInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EcritureTransferts;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotTransfertVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.MouvementTransfertVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionTransfertVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PartLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Transferts intersites publiés aux autres modules (VF-23, VF-58 ; ADR 0134, ADR 0185) : traduit les types publiés vers l'écriture
 * des jambes et la lecture des lots en stock.
 */
public class TransfertsInventaireAdaptateur implements TransfertsInventaire {

    private final MouvementsLecture mouvements;
    private final LotsLecture lots;
    private final EcritureTransferts ecriture;

    /** Positions et lots du site. */
    public record Lectures(MouvementsLecture mouvements, LotsLecture lots) {
    }

    public TransfertsInventaireAdaptateur(Lectures lectures, EcritureTransferts ecriture) {
        this.mouvements = lectures.mouvements();
        this.lots = lectures.lots();
        this.ecriture = ecriture;
    }

    @Override
    @ReferentielBorne
    public List<PositionTransfertVue> positions(LocataireId locataire, String siteId, Set<UUID> denrees) {
        if (denrees.size() > LIGNES_MAX) {
            throw new IllegalArgumentException("au plus " + LIGNES_MAX + " denrées par lecture des positions d'un transfert");
        }
        return mouvements.positionsDesDenrees(locataire, site(siteId), denrees.stream().map(DenreeId::new).collect(Collectors.toSet()))
                .stream().map(TransfertsInventaireAdaptateur::position).toList();
    }

    private static PositionTransfertVue position(PositionVue position) {
        BigDecimal cout = position.quantite().signum() > 0
                ? position.valeur().max(BigDecimal.ZERO).divide(position.quantite(), Position.DECIMALES_COUT, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        return new PositionTransfertVue(position.denreeId(), position.quantite(), cout);
    }

    @Override
    @ReferentielBorne
    public List<LotTransfertVue> lots(LocataireId locataire, LotsDemandes demande) {
        return lots.lots(locataire, site(demande.siteId()), new CriteresLots(Optional.of(new DenreeId(demande.denree())), Optional.empty(),
                Optional.empty()),
                new Pagination(1, LIGNES_MAX)).elements().stream().map(lot -> new LotTransfertVue(lot.id(), lot.numero(), lot.peremption(),
                lot.congeleLe(), lot.restant())).toList();
    }

    @Override
    public List<MouvementTransfertVue> sortir(LocataireId locataire, Jambe jambe) {
        return vues(ecriture.sortir(jambe(locataire, jambe)));
    }

    @Override
    public List<MouvementTransfertVue> entrer(LocataireId locataire, Jambe jambe) {
        return vues(ecriture.entrer(jambe(locataire, jambe)));
    }

    @Override
    public List<MouvementTransfertVue> retourner(LocataireId locataire, Jambe jambe) {
        return vues(ecriture.retourner(jambe(locataire, jambe)));
    }

    private static EcritureTransferts.Jambe jambe(LocataireId locataire, Jambe jambe) {
        return new EcritureTransferts.Jambe(locataire, site(jambe.siteId()),
                new EcritureTransferts.Provenance(jambe.transfert(), jambe.auteur(), jambe.survenuLe()),
                jambe.lignes().stream().map(ligne -> new EcritureTransferts.Ligne(new DenreeId(ligne.denreeId()), ligne.quantite(),
                        ligne.coutUnitaire(), ligne.lots().stream().map(lot -> new PartLot(new LotId(lot.lot()), lot.quantite())).toList()))
                        .toList());
    }

    private static List<MouvementTransfertVue> vues(List<EcritureTransferts.Ecrit> ecrits) {
        return ecrits.stream().map(ecrit -> new MouvementTransfertVue(ecrit.denree().valeur(), ecrit.quantite(), ecrit.coutUnitaire(),
                ecrit.valeur(), ecrit.lots())).toList();
    }

    private static SiteId site(String siteId) {
        return new SiteId(UUID.fromString(siteId));
    }
}
