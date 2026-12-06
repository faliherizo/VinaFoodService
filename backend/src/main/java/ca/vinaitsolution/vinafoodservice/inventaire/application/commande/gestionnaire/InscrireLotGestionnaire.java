package ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.InscrireLotCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EnvironnementEcriture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.RegistreLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.LotValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.QuantiteValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Inscrit en lot une partie du stock présent hors lot (VF-12, EF-34) : la péremption est exigée ; la quantité ne dépasse pas le stock
 * qu'aucun lot ne porte, lu sous le verrou du site. Aucun mouvement n'est écrit : la position se répartit, elle ne change pas.
 */
public class InscrireLotGestionnaire {

    private final ContexteInventaire contexte;
    private final LotValidation validation;
    private final EnvironnementEcriture environnement;

    public InscrireLotGestionnaire(ContexteInventaire contexte, LotValidation validation, EnvironnementEcriture environnement) {
        this.contexte = contexte;
        this.validation = validation;
        this.environnement = environnement;
    }

    /**
     * @throws SiteInventaireIntrouvable si le site est hors de la portée de {@code inventaire.ecrire}, inconnu ou d'un autre tenant
     * @throws ValidationEchouee         sur {@code denreeId}, {@code quantite}, {@code uniteId}, {@code peremption},
     *                                   {@code numeroLot} et {@code lieuId}, toutes à la fois ; puis sur {@code quantite} au-delà du
     *                                   stock hors lot
     */
    public LotId traiter(InscrireLotCommande commande) {
        LocataireId locataire = commande.locataire();
        SiteId site = commande.site();
        contexte.exigerSite(locataire, site, PermissionInventaire.ECRIRE);
        InscrireLotCommande.Saisie saisie = commande.saisie();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<DenreeInventaireVue> denree = validation.denreeActive(locataire, saisie.denree(), erreurs);
        Optional<BigDecimal> quantite = QuantiteValidation.enUnitePrincipale(denree, saisie.quantite(), BornesQuantite::estPositive, erreurs);
        if (saisie.peremption().isEmpty()) {
            erreurs.ajouter("peremption", LotValidation.PEREMPTION_REQUISE);
        }
        Optional<CaracteristiquesLot> caracteristiques = erreurs.champ(() -> new CaracteristiquesLot(saisie.peremption(), saisie.numero(),
                saisie.lieu()));
        validation.verifierLieu(locataire, site, saisie.lieu(), erreurs);
        erreurs.verifier();
        DenreeInventaireVue connue = denree.orElseThrow();
        Ecriture ecriture = new Ecriture(locataire, site, commande.auteur(), environnement.horloge().maintenant());
        RegistreLots lots = environnement.ecriture().lots();
        Lot lot = new Lot(lots.nouvelIdentifiant(), ecriture, new DenreeId(connue.id()), connue.conversions().unitePrincipale(),
                caracteristiques.orElseThrow(), Optional.empty(), Optional.empty());
        return environnement.serialisation().sousVerrou(locataire, site, () -> inscrire(lot, quantite.orElseThrow()));
    }

    private LotId inscrire(Lot lot, BigDecimal quantite) {
        Ecriture ecriture = lot.creation();
        RegistreLots lots = environnement.ecriture().lots();
        BigDecimal position = environnement.ecriture().position(ecriture.locataire(), ecriture.site(), lot.denree()).quantite();
        if (quantite.compareTo(lots.horsLot(ecriture.locataire(), ecriture.site(), lot.denree(), position)) > 0) {
            throw ValidationEchouee.surLeChamp("quantite", LotValidation.HORS_LOT_INSUFFISANT);
        }
        lots.creer(lot, quantite, Optional.empty());
        return lot.id();
    }
}
