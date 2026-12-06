package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConstaterArticleCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesReceptions;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.validator.ConstatValidation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;

/**
 * Constate un article livré (VF-10, EF-39 à EF-41) sur la version lue : le constat s'ajoute au journal de la réception et remplace le
 * précédent de la même denrée ; rien n'est réécrit.
 */
public class ConstaterArticleGestionnaire {

    private final AccesReceptions acces;
    private final ConstatValidation validation;
    private final Horloge horloge;

    public ConstaterArticleGestionnaire(AccesReceptions acces, ConstatValidation validation, Horloge horloge) {
        this.acces = acces;
        this.validation = validation;
        this.horloge = horloge;
    }

    public VersionEnregistreeVue traiter(ConstaterArticleCommande commande) {
        ConstaterArticleCommande.Article article = commande.article();
        Reception reception = acces.exiger(article.locataire(), article.commande(), PermissionApprovisionnement.RECEVOIR);
        ConstatArticle constat = validation.valider(article.locataire(), commande.saisie());
        reception.constater(article.denree(), constat, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        acces.receptions().enregistrer(reception, commande.versionLue());
        return new VersionEnregistreeVue(reception.revision().version().numero());
    }
}
