package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.ConsignerPerteCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.ConsignerPerteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.evenement.PerteEnregistree;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Perte inscrite ou corrigée au registre de la production (VF-13 → inventaire, ADR 0131) : seule une perte de denrée touche le stock. */
@Component
public class PerteEnregistreeEcouteur {

    static final String DENREE = "DENREE";

    private final ConsignerPerteGestionnaire consignation;

    public PerteEnregistreeEcouteur(ConsignerPerteGestionnaire consignation) {
        this.consignation = consignation;
    }

    @EventListener
    public void consigner(PerteEnregistree evenement) {
        PerteEnregistree.Objet objet = evenement.objet();
        Optional<ConsignerPerteCommande.Perdue> perdue = Optional.of(objet).filter(perte -> DENREE.equals(perte.nature()))
                .flatMap(perte -> perte.uniteId().map(unite -> new ConsignerPerteCommande.Perdue(new DenreeId(perte.id()), perte.quantite(),
                        new UniteId(unite))));
        consignation.traiter(new ConsignerPerteCommande(evenement.locataire(), new SiteId(evenement.lieu().siteId()), perdue,
                new ConsignerPerteCommande.Origines(evenement.perteId(), evenement.corrige())));
    }
}
