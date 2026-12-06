package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.ReceptionAttestee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.EnregistrerMouvementCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Réception attestée (VF-10, EF-42 ; ADR 0123, 0130) : une entrée par denrée gardée, au coût figé de la commande, origine
 * {@code RECEPTION}. Synchrone, dans la transaction de l'attestation : un refus de l'inventaire annule l'attestation ; un événement
 * rejoué n'écrit rien (idempotence du point d'entrée). Une ligne reçue avec une date de péremption crée son lot à l'entrée (VF-12,
 * ADR 0132) ; le numéro de lot du fournisseur n'est pas encore saisi au constat.
 */
@Component
public class ReceptionAttesteeEcouteur {

    private final EnregistrerMouvementGestionnaire enregistrement;

    public ReceptionAttesteeEcouteur(EnregistrerMouvementGestionnaire enregistrement) {
        this.enregistrement = enregistrement;
    }

    @EventListener
    public void mettreEnInventaire(ReceptionAttestee evenement) {
        OrigineMouvement origine = new OrigineMouvement(TypeOrigine.RECEPTION, evenement.reception());
        EnregistrerMouvementCommande.Provenance provenance = new EnregistrerMouvementCommande.Provenance(origine,
                evenement.attestation().par(), evenement.attestation().le());
        evenement.entrees().forEach(entree -> enregistrement.traiter(new EnregistrerMouvementCommande(evenement.locataire(),
                new SiteId(evenement.site()), entree(entree), provenance)));
    }

    private static EnregistrerMouvementCommande.Mouvement entree(ReceptionAttestee.Entree entree) {
        CaracteristiquesLot lot = new CaracteristiquesLot(entree.peremption(), Optional.empty(), Optional.empty());
        return new EnregistrerMouvementCommande.Mouvement(new DenreeId(entree.denree()), NatureMouvement.ENTREE,
                new QuantiteSaisie(Optional.of(entree.quantite()), Optional.of(new UniteId(entree.unite()))),
                Optional.of(entree.coutUnitaire()), Optional.of(lot).filter(CaracteristiquesLot::estIdentifiable));
    }
}
