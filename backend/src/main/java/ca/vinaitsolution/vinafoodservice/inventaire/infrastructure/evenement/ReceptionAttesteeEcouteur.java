package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.ReceptionAttestee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.EnregistrerMouvementCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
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
 * rejoué n'écrit rien (idempotence du point d'entrée). La date de péremption est transportée pour les lots de VF-12.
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
                new SiteId(evenement.site()), new EnregistrerMouvementCommande.Mouvement(new DenreeId(entree.denree()), NatureMouvement.ENTREE,
                new QuantiteSaisie(Optional.of(entree.quantite()), Optional.of(new UniteId(entree.unite()))),
                Optional.of(entree.coutUnitaire())), provenance)));
    }
}
