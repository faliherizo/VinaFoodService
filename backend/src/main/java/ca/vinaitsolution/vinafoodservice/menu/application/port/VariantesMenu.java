package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.GabaritMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;

import java.util.Map;
import java.util.Set;

/**
 * Variantes servies vues du menu (VF-89 ; couche anticorruption vers le port publié {@code recette.VariantesServies}) : les gabarits
 * parmi des mets, et le contrôle des variantes choisies sur la version active. Seules les versions actives sont lues.
 */
public interface VariantesMenu {

    /** Gabarits parmi ces mets (au plus 500) ; un mets qui n'est pas un gabarit, inconnu ou d'un autre tenant est absent. */
    Map<RecetteId, GabaritMetsVue> gabarits(LocataireId locataire, Set<RecetteId> mets);

    /** Mets dont la variante n'est pas prévue par la version active (ou qui n'en ont plus) ; vide si toutes s'appliquent. */
    Set<RecetteId> nonPrevues(LocataireId locataire, Map<RecetteId, VarianteServie> variantes);
}
