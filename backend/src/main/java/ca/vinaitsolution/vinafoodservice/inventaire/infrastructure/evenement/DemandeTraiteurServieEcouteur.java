package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.ConsignerTraiteurCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.ConsignerTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.DemandeTraiteurServie;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Demande de traiteur servie (VF-30 → inventaire, ADR 0145) : sortie des articles de la proposition, dans la même transaction. */
@Component
public class DemandeTraiteurServieEcouteur {

    private final ConsignerTraiteurGestionnaire consignation;

    public DemandeTraiteurServieEcouteur(ConsignerTraiteurGestionnaire consignation) {
        this.consignation = consignation;
    }

    @EventListener
    public void consigner(DemandeTraiteurServie evenement) {
        consignation.traiter(new ConsignerTraiteurCommande(evenement.locataire(), new SiteId(evenement.siteId()), evenement.demandeId(),
                new ConsignerTraiteurCommande.Servis(evenement.articles().stream().map(article -> new ConsignerTraiteurCommande.Article(
                        article.rang(), "METS".equals(article.nature()), article.objetId(), article.quantite(), article.uniteId()))
                        .toList(), new Acteur(evenement.service().par()), evenement.service().le())));
    }
}
