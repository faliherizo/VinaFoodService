package ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.RetirerDenreeCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

/**
 * Retire une denrée du catalogue (EF-29), sur la version lue (ADR 0040) : elle n'est plus proposée mais reste lisible, puisque les
 * données passées la citent. Le refus d'un retrait employé par une recette active viendra avec le bottin (VF-04).
 */
public class RetirerDenreeGestionnaire extends EditionDenreeGestionnaire {

    public RetirerDenreeGestionnaire(Services services) {
        super(services);
    }

    @ModificationConfiguration(domaine = "catalogue.denree.retirer", objet = "denree")
    public VersionAgregat traiter(RetirerDenreeCommande commande) {
        Denree courante = charger(commande.locataire(), commande.denree());
        return enregistrer(courante.retirer(modification(commande.versionLue(), commande.auteur())), commande.versionLue());
    }
}
