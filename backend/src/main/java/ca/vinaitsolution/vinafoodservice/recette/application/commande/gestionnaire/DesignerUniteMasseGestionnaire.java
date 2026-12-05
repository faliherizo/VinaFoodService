package ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.DesignerUniteMasseCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.ParametresNutrition;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.ParametresNutritionRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;

import java.util.UUID;

/**
 * Désigne l'unité « gramme » du tenant sur la version lue (VF-05b, CA-1 ; ADR 0040, 0118) : elle vaut pour toutes les recettes,
 * d'où la portée de tout le tenant exigée ; la désignation est consignée au journal de configuration.
 */
public class DesignerUniteMasseGestionnaire {

    private final ParametresNutritionRepository parametres;
    private final ReferencesRecette references;
    private final PorteeRecette portee;
    private final Horloge horloge;

    public DesignerUniteMasseGestionnaire(ParametresNutritionRepository parametres, ReferencesRecette references, PorteeRecette portee,
                                          Horloge horloge) {
        this.parametres = parametres;
        this.references = references;
        this.portee = portee;
        this.horloge = horloge;
    }

    /**
     * @throws RecetteHorsPortee  sans {@code recette.approuver} sur tout le tenant
     * @throws ValidationEchouee sur {@code uniteMasseId} si l'unité n'est pas en vigueur dans le catalogue des unités
     */
    @ModificationConfiguration(domaine = "recette.nutrition.designer")
    public VersionAgregat traiter(DesignerUniteMasseCommande commande) {
        if (!portee.estOuverte(PermissionRecette.APPROUVER)) {
            throw new RecetteHorsPortee();
        }
        UUID gramme = commande.uniteMasseId()
                .filter(unite -> references.enVigueur(commande.locataire(), ReferencesRecette.Usage.UNITES).contains(unite))
                .orElseThrow(() -> ValidationEchouee.surLeChamp("uniteMasseId", ParametresNutrition.UNITE_INCONNUE));
        ParametresNutrition designes = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresNutrition.parDefaut(commande.locataire()))
                .designer(new UniteId(gramme), new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(designes, commande.versionLue());
        return designes.revision().version();
    }
}
