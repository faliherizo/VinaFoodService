package ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.CongelerCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EnvironnementEcriture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.RegistreLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.CongelationValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.CongelationValidee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SurplusInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.CongelationRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CongelationId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ProduitCongele;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Inscrit une congélation au registre (VF-12, EF-44 ; ADR 0133), sous le verrou du site. Un surplus ne se congèle pas au-delà de ses
 * portions. Une denrée passe d'un de ses lots, ou de son stock hors lot, à un nouveau lot congelé dont la péremption est la date
 * limite d'utilisation : la position de l'inventaire ne change pas, aucun mouvement n'est écrit.
 */
public class CongelerGestionnaire {

    private final ContexteInventaire contexte;
    private final CongelationValidation validation;
    private final CongelationRepository congelations;
    private final EnvironnementEcriture environnement;

    public CongelerGestionnaire(ContexteInventaire contexte, CongelationValidation validation, CongelationRepository congelations,
                                EnvironnementEcriture environnement) {
        this.contexte = contexte;
        this.validation = validation;
        this.congelations = congelations;
        this.environnement = environnement;
    }

    /**
     * @throws SiteInventaireIntrouvable si le site est hors de la portée de {@code inventaire.ecrire}, inconnu ou d'un autre tenant
     * @throws ValidationEchouee         sur les champs de la saisie ; puis sur {@code quantite} au-delà de ce qui est disponible
     */
    public CongelationId traiter(CongelerCommande commande) {
        contexte.exigerSite(commande.locataire(), commande.site(), PermissionInventaire.ECRIRE);
        CongelationValidee congelation = validation.valider(commande);
        Ecriture ecriture = new Ecriture(commande.locataire(), commande.site(), commande.auteur(), environnement.horloge().maintenant());
        return environnement.serialisation().sousVerrou(commande.locataire(), commande.site(), () -> inscrire(ecriture, congelation));
    }

    private CongelationId inscrire(Ecriture ecriture, CongelationValidee validee) {
        CongelationValidee.Produit produit = validee.produit();
        Optional<DenreeInventaireVue> denree = produit.denree();
        ProduitCongele congele = produit.surplus().map(surplus -> surplus(ecriture, surplus, produit.quantite()))
                .orElseGet(() -> denree(ecriture, validee));
        Congelation congelation = new Congelation(new CongelationId(environnement.identifiants().nouveau()), ecriture, congele,
                new Congelation.Quantite(produit.quantite(), denree.map(vue -> vue.conversions().unitePrincipale())),
                validee.conservation(), validee.emplacement());
        congelations.ajouter(congelation);
        return congelation.id();
    }

    private ProduitCongele surplus(Ecriture ecriture, SurplusInventaireVue surplus, BigDecimal portions) {
        SurplusId id = new SurplusId(surplus.id());
        if (congelations.congeleDuSurplus(ecriture.locataire(), id).add(portions).compareTo(surplus.portions()) > 0) {
            throw ValidationEchouee.surLeChamp("quantite", Congelation.QUANTITE_DEPASSEE);
        }
        return ProduitCongele.surplus(id, surplus.nomMets());
    }

    private ProduitCongele denree(Ecriture ecriture, CongelationValidee validee) {
        DenreeInventaireVue vue = validee.produit().denree().orElseThrow();
        DenreeId denree = new DenreeId(vue.id());
        BigDecimal quantite = validee.produit().quantite();
        RegistreLots lots = environnement.ecriture().lots();
        Optional<Lot> origine = validee.produit().lot();
        BigDecimal disponible = origine.map(lot -> lots.restant(ecriture.locataire(), lot.id())).orElseGet(() -> lots.horsLot(
                ecriture.locataire(), ecriture.site(), denree, environnement.ecriture().position(ecriture.locataire(), ecriture.site(), denree)
                        .quantite()));
        if (quantite.compareTo(disponible) > 0) {
            throw ValidationEchouee.surLeChamp("quantite", Congelation.QUANTITE_DEPASSEE);
        }
        Lot.MiseAuCongelateur mise = new Lot.MiseAuCongelateur(validee.conservation().congeleLe(),
                validee.conservation().utiliserAuPlusTard(), validee.emplacement().lieu());
        Lot congele = origine.map(lot -> lot.congeler(lots.nouvelIdentifiant(), ecriture, mise)).orElseGet(() -> new Lot(
                lots.nouvelIdentifiant(), ecriture, denree, vue.conversions().unitePrincipale(), mise.caracteristiques(),
                Optional.of(mise.congeleLe()), Optional.empty()));
        lots.congeler(congele, quantite);
        return ProduitCongele.denree(denree, congele.id(), vue.nom());
    }
}
