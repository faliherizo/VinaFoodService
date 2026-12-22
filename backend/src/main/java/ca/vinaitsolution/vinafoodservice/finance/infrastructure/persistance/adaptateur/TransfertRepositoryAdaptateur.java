package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ChargeInterne;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LotTransfere;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.LigneTransfertDepot;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.LotTransfertDepot;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.TransfertDepot;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.FinancePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Spring Data JPA / Hibernate (ADR 0009, 0189) dans la portée du tenant : insertions HQL du transfert et de ses lignes ; suivi par une
 * mise à jour conditionnelle sur la version lue, puis la valorisation et la quantité reçue des lignes (colonnes accordées seules), leurs
 * parts de lots (remplacées, VF-58), puis la charge interne d'une réception, dans la même transaction (ADR 0040, 0134, 0185).
 */
@Repository
public class TransfertRepositoryAdaptateur implements TransfertRepository {

    private static final String INSERTION_TRANSFERT = """
            insert into TransfertJpa (locataireId, id, numero, nature, siteEmetteurId, siteBeneficiaireId, typeChargeId, etat, version,
                                      envoyePar, envoyeLe, modifiePar, modifieLe, expedieLe)
            values (:locataire, :id, :numero, :nature, :emetteur, :beneficiaire, :type, :etat, :version, :par, :le, :par, :le,
                    :expedieLe)""";
    private static final String INSERTION_LIGNE = """
            insert into LigneTransfertJpa (locataireId, transfertId, rang, objetId, objetNom, uniteId, quantite, coutUnitaire, valeur)
            values (:locataire, :transfert, :rang, :objet, :nom, :unite, :quantite, :cout, :valeur)""";
    /** Suivi d'un transfert sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    private static final String MISE_A_JOUR_TRANSFERT = """
            update TransfertJpa t set t.etat = :etat, t.version = :version, t.modifiePar = :par, t.modifieLe = :le,
                   t.decidePar = :decidePar, t.decideLe = :decideLe, t.motifRefus = :motifRefus, t.expedieLe = :expedieLe,
                   t.recuPar = :recuPar, t.recuLe = :recuLe, t.motifEcart = :motifEcart, t.annulePar = :annulePar,
                   t.annuleLe = :annuleLe, t.motifAnnulation = :motifAnnulation
            where t.locataireId = :locataire and t.id = :id and t.version = :versionLue""";
    /** Parts de lots d'une ligne (VF-58) : remplacées en entier à chaque écriture du suivi. */
    private static final String SUPPRESSION_LOTS = """
            delete from LotTransfertJpa l where l.locataireId = :locataire and l.transfertId = :transfert""";
    private static final String INSERTION_LOT = """
            insert into LotTransfertJpa (locataireId, transfertId, rang, ordre, lotId, numero, peremption, congeleLe, quantite)
            values (:locataire, :transfert, :rang, :ordre, :lot, :numero, :peremption, :congeleLe, :quantite)""";
    /** Valorisation figée à l'expédition et quantité reçue d'une ligne. */
    private static final String MISE_A_JOUR_LIGNE = """
            update LigneTransfertJpa l set l.coutUnitaire = :cout, l.valeur = :valeur, l.quantiteRecue = :recue
            where l.locataireId = :locataire and l.transfertId = :transfert and l.rang = :rang""";
    private static final String INSERTION_CHARGE = """
            insert into ChargeInterneJpa (locataireId, id, transfertId, siteId, siteOrigineId, typeChargeId, montant, inscritePar,
                                          inscriteLe)
            values (:locataire, :id, :transfert, :site, :origine, :type, :montant, :par, :le)""";

    private final TransfertDepot transferts;
    private final LigneTransfertDepot lignes;
    private final LotTransfertDepot lots;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    /** Les trois dépôts de l'agrégat : transfert, lignes et parts de lots. */
    public record Depots(TransfertDepot transferts, LigneTransfertDepot lignes, LotTransfertDepot lots) {
    }

    public TransfertRepositoryAdaptateur(Depots depots, EntityManager entites, PorteeLocataire portee) {
        this.transferts = depots.transferts();
        this.lignes = depots.lignes();
        this.lots = depots.lots();
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(TransfertIntersite transfert) {
        portee.appliquer(transfert.locataire());
        TransfertIntersite.Entete entete = transfert.entete();
        entites.createQuery(INSERTION_TRANSFERT).setParameter("locataire", transfert.locataire().valeur())
                .setParameter("id", transfert.id().valeur()).setParameter("numero", entete.numero().valeur())
                .setParameter("nature", entete.nature().name()).setParameter("emetteur", entete.itineraire().emetteur().valeur())
                .setParameter("beneficiaire", entete.itineraire().beneficiaire().valeur()).setParameter("type", entete.typeCharge().valeur())
                .setParameter("etat", transfert.etat().name()).setParameter("version", transfert.revision().version().numero())
                .setParameter("par", transfert.envoi().par().sujet()).setParameter("le", transfert.envoi().le())
                .setParameter("expedieLe", transfert.suivi().expedieLe().orElse(null)).executeUpdate();
        transfert.lignes().forEach(ligne -> entites.createQuery(INSERTION_LIGNE)
                .setParameter("locataire", transfert.locataire().valeur()).setParameter("transfert", transfert.id().valeur())
                .setParameter("rang", ligne.rang()).setParameter("objet", ligne.objet().id()).setParameter("nom", ligne.objet().nom())
                .setParameter("unite", ligne.objet().uniteId().orElse(null)).setParameter("quantite", ligne.quantite().valeur())
                .setParameter("cout", ligne.valorisation().coutUnitaire()).setParameter("valeur", ligne.valorisation().valeur())
                .executeUpdate());
        ecrireLots(transfert);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TransfertIntersite> charger(LocataireId locataire, TransfertId transfert) {
        portee.appliquer(locataire);
        return transferts.findByLocataireIdAndId(locataire.valeur(), transfert.valeur()).map(ligne -> FinancePersistanceMappeur
                .transfert(ligne, lignes.findByLocataireIdAndTransfertIdOrderByRang(locataire.valeur(), transfert.valeur()),
                        lots.findByLocataireIdAndTransfertIdOrderByRangAscOrdreAsc(locataire.valeur(), transfert.valeur())));
    }

    @Override
    @Transactional
    public void enregistrer(TransfertIntersite transfert, VersionAgregat versionLue, Optional<ChargeInterne> charge) {
        portee.appliquer(transfert.locataire());
        if (ecrireSuivi(transfert, versionLue) == 0) {
            entites.clear();
            throw charger(transfert.locataire(), transfert.id()).map(TransfertIntersite::revision).orElse(transfert.revision()).concurrente();
        }
        transfert.lignes().forEach(ligne -> ecrireLigne(transfert, ligne));
        entites.createQuery(SUPPRESSION_LOTS).setParameter("locataire", transfert.locataire().valeur())
                .setParameter("transfert", transfert.id().valeur()).executeUpdate();
        ecrireLots(transfert);
        charge.ifPresent(this::inscrire);
        entites.flush();
        entites.clear();
    }

    private int ecrireSuivi(TransfertIntersite transfert, VersionAgregat versionLue) {
        Revision revision = transfert.revision();
        TransfertIntersite.Suivi suivi = transfert.suivi();
        Optional<Acte> decision = suivi.decision().acte();
        Optional<Acte> reception = suivi.reception().map(TransfertIntersite.Reception::acte);
        Optional<TransfertIntersite.Annulation> annulation = suivi.annulation();
        return entites.createQuery(MISE_A_JOUR_TRANSFERT).setParameter("etat", transfert.etat().name())
                .setParameter("version", revision.version().numero()).setParameter("par", revision.auteur().map(Acteur::sujet).orElseThrow())
                .setParameter("le", revision.le()).setParameter("decidePar", decision.map(acte -> acte.par().sujet()).orElse(null))
                .setParameter("decideLe", decision.map(Acte::le).orElse(null))
                .setParameter("motifRefus", suivi.decision().motifRefus().map(Motif::valeur).orElse(null))
                .setParameter("expedieLe", suivi.expedieLe().orElse(null))
                .setParameter("recuPar", reception.map(acte -> acte.par().sujet()).orElse(null))
                .setParameter("recuLe", reception.map(Acte::le).orElse(null))
                .setParameter("motifEcart", suivi.reception().flatMap(TransfertIntersite.Reception::motifEcart).map(Motif::valeur).orElse(null))
                .setParameter("annulePar", annulation.map(annulee -> annulee.acte().par().sujet()).orElse(null))
                .setParameter("annuleLe", annulation.map(annulee -> annulee.acte().le()).orElse(null))
                .setParameter("motifAnnulation", annulation.map(annulee -> annulee.motif().valeur()).orElse(null))
                .setParameter("locataire", transfert.locataire().valeur()).setParameter("id", transfert.id().valeur())
                .setParameter("versionLue", versionLue.numero()).executeUpdate();
    }

    private void ecrireLigne(TransfertIntersite transfert, LigneTransfert ligne) {
        entites.createQuery(MISE_A_JOUR_LIGNE).setParameter("cout", ligne.valorisation().coutUnitaire())
                .setParameter("valeur", ligne.valorisation().valeur())
                .setParameter("recue", ligne.quantiteRecue().map(Quantite::valeur).orElse(null))
                .setParameter("locataire", transfert.locataire().valeur()).setParameter("transfert", transfert.id().valeur())
                .setParameter("rang", ligne.rang()).executeUpdate();
    }

    private void ecrireLots(TransfertIntersite transfert) {
        transfert.lignes().forEach(ligne -> {
            for (int ordre = 0; ordre < ligne.lots().size(); ordre++) {
                LotTransfere lot = ligne.lots().get(ordre);
                LotTransfere.Tracabilite tracabilite = lot.tracabilite();
                entites.createQuery(INSERTION_LOT).setParameter("locataire", transfert.locataire().valeur())
                        .setParameter("transfert", transfert.id().valeur()).setParameter("rang", ligne.rang()).setParameter("ordre", ordre + 1)
                        .setParameter("lot", lot.lot()).setParameter("numero", tracabilite.numero().orElse(null))
                        .setParameter("peremption", tracabilite.peremption().orElse(null))
                        .setParameter("congeleLe", tracabilite.congeleLe().orElse(null))
                        .setParameter("quantite", lot.quantite().valeur()).executeUpdate();
            }
        });
    }

    private void inscrire(ChargeInterne charge) {
        entites.createQuery(INSERTION_CHARGE).setParameter("locataire", charge.locataire().valeur())
                .setParameter("id", charge.id().valeur()).setParameter("transfert", charge.transfert().valeur())
                .setParameter("site", charge.imputation().site().valeur()).setParameter("origine", charge.imputation().origine().valeur())
                .setParameter("type", charge.imputation().type().valeur()).setParameter("montant", charge.montant())
                .setParameter("par", charge.inscrite().par().sujet()).setParameter("le", charge.inscrite().le()).executeUpdate();
    }
}
