package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransfertIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;

import java.util.function.Function;

/**
 * Agrégat d'un transfert chargé par une <strong>commande</strong> (ADR 0003) : le transfert du tenant dont le site qui agit —
 * l'émetteur pour une décision, le bénéficiaire pour une réception — est dans la portée de la permission (ADR 0101) ; sinon il
 * n'existe pas pour l'appelant (404).
 */
public record AccesTransferts(TransfertRepository transferts, PorteeUtilisateur portee) {

    /** @throws TransfertIntrouvable si le transfert est inconnu, d'un autre tenant ou hors portée */
    public TransfertIntersite exiger(LocataireId locataire, TransfertId transfert, PermissionFinance permission,
                                     Function<Itineraire, SiteId> site) {
        return transferts.charger(locataire, transfert)
                .filter(trouve -> portee.autorise(permission.code(), site.apply(trouve.entete().itineraire()).valeur().toString()))
                .orElseThrow(TransfertIntrouvable::new);
    }

    /**
     * Transfert du tenant dont le site émetteur <strong>ou</strong> le site bénéficiaire est dans la portée de la permission (VF-58) :
     * l'un l'annule, l'autre le refuse à l'arrivée.
     *
     * @throws TransfertIntrouvable si le transfert est inconnu, d'un autre tenant ou hors portée des deux côtés
     */
    public TransfertIntersite exigerDeLUnDesSites(LocataireId locataire, TransfertId transfert, PermissionFinance permission) {
        return transferts.charger(locataire, transfert).filter(trouve -> estDansLaPortee(permission, trouve.entete().itineraire().emetteur())
                || estDansLaPortee(permission, trouve.entete().itineraire().beneficiaire())).orElseThrow(TransfertIntrouvable::new);
    }

    private boolean estDansLaPortee(PermissionFinance permission, SiteId site) {
        return portee.autorise(permission.code(), site.valeur().toString());
    }
}
