package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.TransfertsInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EcritureTransferts;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.MouvementTransfertVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionTransfertVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Transferts intersites publiés aux autres modules (VF-23, ADR 0134) : traduit les types publiés vers l'écriture des jambes. */
public class TransfertsInventaireAdaptateur implements TransfertsInventaire {

    private final MouvementsLecture mouvements;
    private final EcritureTransferts ecriture;

    public TransfertsInventaireAdaptateur(MouvementsLecture mouvements, EcritureTransferts ecriture) {
        this.mouvements = mouvements;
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
    public List<MouvementTransfertVue> sortir(LocataireId locataire, Jambe jambe) {
        return vues(ecriture.sortir(jambe(locataire, jambe)));
    }

    @Override
    public List<MouvementTransfertVue> entrer(LocataireId locataire, Jambe jambe) {
        return vues(ecriture.entrer(jambe(locataire, jambe)));
    }

    private static EcritureTransferts.Jambe jambe(LocataireId locataire, Jambe jambe) {
        return new EcritureTransferts.Jambe(locataire, site(jambe.siteId()),
                new EcritureTransferts.Provenance(jambe.transfert(), jambe.auteur(), jambe.survenuLe()),
                jambe.lignes().stream().map(ligne -> new EcritureTransferts.Ligne(new DenreeId(ligne.denreeId()), ligne.quantite(),
                        ligne.coutUnitaire())).toList());
    }

    private static List<MouvementTransfertVue> vues(List<EcritureTransferts.Ecrit> ecrits) {
        return ecrits.stream().map(ecrit -> new MouvementTransfertVue(ecrit.denree().valeur(), ecrit.quantite(), ecrit.coutUnitaire(),
                ecrit.valeur())).toList();
    }

    private static SiteId site(String siteId) {
        return new SiteId(UUID.fromString(siteId));
    }
}
