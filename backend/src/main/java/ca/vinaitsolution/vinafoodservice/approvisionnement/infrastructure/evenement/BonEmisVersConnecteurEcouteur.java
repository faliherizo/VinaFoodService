package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LigneCommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeEmis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EnvoisBons;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonAEnvoyerVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneBonVue;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Bon de commande émis (VF-28, EF-37) : le bon validé entre dans la boîte d'envoi du module integration, dans la transaction de la
 * validation ; l'appel au fournisseur se fait plus tard, hors transaction (ADR 0157). Aucun appel réseau ici.
 */
@Component
public class BonEmisVersConnecteurEcouteur {

    private final CommandeLecture commandes;
    private final EnvoisBons envois;

    public BonEmisVersConnecteurEcouteur(CommandeLecture commandes, EnvoisBons envois) {
        this.commandes = commandes;
        this.envois = envois;
    }

    @EventListener
    public void programmer(BonDeCommandeEmis evenement) {
        commandes.commande(evenement.locataire(), new CommandeId(evenement.commande()))
                .ifPresent(detail -> envois.programmer(evenement.locataire(), bon(detail)));
    }

    static BonAEnvoyerVue bon(CommandeDetailVue detail) {
        CommandeVue commande = detail.commande();
        return new BonAEnvoyerVue(commande.id(), commande.numero(), commande.destination().fournisseurId(),
                commande.destination().siteId(), commande.livraisonLe(), detail.lignes().stream()
                .filter(ligne -> ligne.commandee().quantite().signum() > 0).map(BonEmisVersConnecteurEcouteur::ligne).toList());
    }

    private static LigneBonVue ligne(LigneCommandeVue ligne) {
        return new LigneBonVue(ligne.article().codeProduit(), ligne.denree().nom(), ligne.article().format(),
                ligne.commandee().quantite(), ligne.commandee().prix());
    }
}
