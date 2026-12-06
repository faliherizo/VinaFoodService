package ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.AjusterInventaireCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EnvironnementEcriture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.AjustementValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.AjustementValidee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;

import java.util.Optional;

/** Ajustement motivé (VF-11, CA-5) : un mouvement {@code AJUSTEMENT} valorisé au coût moyen, ajouté sous le verrou du site. */
public class AjusterInventaireGestionnaire {

    private final ContexteInventaire contexte;
    private final AjustementValidation validation;
    private final EnvironnementEcriture environnement;

    public AjusterInventaireGestionnaire(ContexteInventaire contexte, AjustementValidation validation, EnvironnementEcriture environnement) {
        this.contexte = contexte;
        this.validation = validation;
        this.environnement = environnement;
    }

    /**
     * @throws SiteInventaireIntrouvable si le site est hors de la portée de {@code inventaire.ecrire}, inconnu ou d'un autre tenant
     * @throws ValidationEchouee         sur les champs de la saisie, toutes les erreurs à la fois
     */
    public MouvementId traiter(AjusterInventaireCommande commande) {
        contexte.exigerSite(commande.locataire(), commande.site(), PermissionInventaire.ECRIRE);
        AjustementValidee ajustement = validation.valider(commande.locataire(), commande.saisie());
        DemandeMouvement demande = new DemandeMouvement(new DenreeId(ajustement.denree().id()), NatureMouvement.AJUSTEMENT,
                ajustement.quantite(), ajustement.denree().conversions().unitePrincipale(), Optional.empty(),
                DemandeMouvement.Justification.parMotif(ajustement.motif()));
        Ecriture ecriture = new Ecriture(commande.locataire(), commande.site(), commande.auteur(), environnement.horloge().maintenant());
        return environnement.serialisation().sousVerrou(commande.locataire(), commande.site(),
                () -> environnement.ecriture().ajouter(ecriture, demande)).id();
    }
}
