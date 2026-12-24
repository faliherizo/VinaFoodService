package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.AttesterReceptionCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesReceptions;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CanalVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.DemandeRemboursementEmise;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.ReceptionAttestee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Attestation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DemandeRemboursement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EntreeRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroLotFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;

/**
 * Atteste une réception (VF-10, EF-40, EF-42 ; ADR 0130) : dans une seule unité de travail, la réception se fige, {@link ReceptionAttestee}
 * met en inventaire ce qui est gardé (abonné du module inventaire) et {@link DemandeRemboursementEmise} adresse la demande de
 * remboursement au canal du fournisseur (boîte d'envoi) ; l'échec de l'un annule le tout. Le reliquat peut rester attendu (VF-91).
 */
public class AttesterReceptionGestionnaire {

    public static final String ATTESTATION_REQUISE = "approvisionnement.reception.attestation-requise";

    private final AccesReceptions acces;
    private final CanalFournisseurLecture canaux;
    private final Services services;

    /** Horloge, unité de travail et publication des événements. */
    public record Services(Horloge horloge, UniteDeTravail unite, PublicateurEvenements publicateur) {
    }

    public AttesterReceptionGestionnaire(AccesReceptions acces, CanalFournisseurLecture canaux, Services services) {
        this.acces = acces;
        this.canaux = canaux;
        this.services = services;
    }

    public VersionEnregistreeVue traiter(AttesterReceptionCommande commande) {
        if (!commande.atteste()) {
            throw ValidationEchouee.surLeChamp("atteste", ATTESTATION_REQUISE);
        }
        Reception reception = acces.exiger(commande.locataire(), commande.commande(), PermissionApprovisionnement.RECEVOIR);
        Attestation attestation = reception.attester(new Modification(commande.versionLue(), commande.auteur(),
                services.horloge().maintenant()), commande.reliquatAttendu());
        return services.unite().executer(() -> {
            acces.receptions().enregistrer(reception, commande.versionLue());
            services.publicateur().publier(miseEnInventaire(reception, attestation));
            attestation.demande().ifPresent(demande -> services.publicateur().publier(remboursement(reception, demande)));
            return new VersionEnregistreeVue(reception.revision().version().numero());
        });
    }

    private static ReceptionAttestee miseEnInventaire(Reception reception, Attestation attestation) {
        Reception.Origine origine = reception.entete().origine();
        return new ReceptionAttestee(reception.locataire(), new ReceptionAttestee.Origine(reception.id().valeur(),
                origine.commande().valeur(), origine.site().valeur()),
                new ReceptionAttestee.Attestation(attestation.par().par(), attestation.par().le()),
                attestation.entrees().stream().map(AttesterReceptionGestionnaire::entree).toList());
    }

    private static ReceptionAttestee.Entree entree(EntreeRecue entree) {
        return new ReceptionAttestee.Entree(entree.denree().valeur(), entree.quantite().valeur(), entree.quantite().unite().valeur(),
                entree.coutUnitaire(), entree.peremption(), entree.lot().map(NumeroLotFournisseur::valeur),
                entree.lieu().map(LieuStockageId::valeur));
    }

    private DemandeRemboursementEmise remboursement(Reception reception, DemandeRemboursement demande) {
        Reception.Origine origine = reception.entete().origine();
        CanalVue canal = canaux.canal(reception.locataire(), origine.fournisseur()).orElse(CanalVue.JAMAIS_REGLE);
        return new DemandeRemboursementEmise(reception.locataire(), origine.commande().valeur(), demande.numero().valeur(),
                canal.courriel());
    }
}
