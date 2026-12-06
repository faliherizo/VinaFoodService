package ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.RetirerCongelationCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EnvironnementEcriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.RetraitCongelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.CongelationIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.RetraitParInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.CongelationRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;

import java.math.BigDecimal;

/**
 * Sort du congélateur une partie d'un surplus congelé (VF-12, EF-44) : un retrait en ajout seul, contrôlé sous le verrou du site
 * contre ce qui reste. Une denrée congelée se consomme par les mouvements de l'inventaire (409).
 */
public class RetirerCongelationGestionnaire {

    private final ContexteInventaire contexte;
    private final CongelationRepository congelations;
    private final EnvironnementEcriture environnement;

    public RetirerCongelationGestionnaire(ContexteInventaire contexte, CongelationRepository congelations,
                                          EnvironnementEcriture environnement) {
        this.contexte = contexte;
        this.congelations = congelations;
        this.environnement = environnement;
    }

    /**
     * @throws CongelationIntrouvable si l'inscription est inconnue, d'un autre tenant ou d'un site hors de la portée d'écriture
     * @throws RetraitParInventaire   si le produit est une denrée
     * @throws ValidationEchouee      sur {@code quantite} invalide ou au-delà de ce qui reste au congélateur
     */
    public void traiter(RetirerCongelationCommande commande) {
        Congelation congelation = congelations.congelation(commande.locataire(), commande.congelation())
                .filter(trouvee -> contexte.autorise(trouvee.ecriture().site(), PermissionInventaire.ECRIRE))
                .orElseThrow(CongelationIntrouvable::new);
        congelation.verifierRetrait(BigDecimal.ZERO, BigDecimal.ZERO);
        BigDecimal quantite = commande.quantite().filter(valeur -> BornesQuantite.estPositive(commande.quantite()))
                .orElseThrow(() -> ValidationEchouee.surLeChamp("quantite", BornesQuantite.QUANTITE_INVALIDE));
        Ecriture ecriture = new Ecriture(commande.locataire(), congelation.ecriture().site(), commande.auteur(),
                environnement.horloge().maintenant());
        RetraitCongelation retrait = new RetraitCongelation(environnement.identifiants().nouveau(), congelation.id(), quantite, ecriture);
        environnement.serialisation().sousVerrou(commande.locataire(), ecriture.site(), () -> {
            congelation.verifierRetrait(congelations.retire(commande.locataire(), congelation.id()), quantite);
            congelations.retirer(retrait);
            return retrait.id();
        });
    }
}
