package ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.RetirerArticleCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

/** Retire l'article d'un fournisseur (EF-29), sur la version lue (ADR 0040) ; l'article reste lisible, jamais supprimé. */
public class RetirerArticleGestionnaire extends EditionDenreeGestionnaire {

    public RetirerArticleGestionnaire(Services services) {
        super(services);
    }

    @ModificationConfiguration(domaine = "catalogue.article.retirer", objet = "denree")
    public VersionAgregat traiter(RetirerArticleCommande commande) {
        Denree courante = charger(commande.locataire(), commande.denree());
        return enregistrer(courante.retirerArticle(commande.article(), modification(commande.versionLue(), commande.auteur())),
                commande.versionLue());
    }
}
