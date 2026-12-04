package ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.critere.CriteresRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.ListerRecettesRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.service.AllergenesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.AllergenePresenceVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteResumeVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Bottin de recettes (CA-11) : l'allergène exclu devient la liste des denrées qui le portent (lue au catalogue), filtrée en base ;
 * les allergènes de la page sont calculés en une seule lecture du catalogue.
 */
public class ListerRecettesGestionnaire {

    private final RecetteLecture lecture;
    private final DenreesRecette denrees;
    private final PorteeRecette portee;

    public ListerRecettesGestionnaire(RecetteLecture lecture, DenreesRecette denrees, PorteeRecette portee) {
        this.lecture = lecture;
        this.denrees = denrees;
        this.portee = portee;
    }

    public Page<RecetteResumeVue> traiter(ListerRecettesRequete requete) {
        if (!portee.estOuverte(PermissionRecette.LIRE)) {
            throw new RecetteHorsPortee();
        }
        ListerRecettesRequete.Filtres filtres = requete.filtres();
        CriteresRecettes criteres = new CriteresRecettes(filtres.recherche(), filtres.typePlat(), filtres.etat(),
                filtres.allergeneExclu().map(allergene -> denrees.contenantAllergene(requete.locataire(), new AllergeneId(allergene))));
        Page<RecetteResumeVue> page = lecture.recettes(requete.locataire(), criteres, requete.pagination());
        Map<UUID, DenreeIngredientVue> connues = connues(requete.locataire(), page);
        return page.convertir(recette -> recette.avecAllergenes(AllergenesRecette.calculer(recette.denrees(), connues).stream()
                .map(calcule -> new AllergenePresenceVue(calcule.allergene().valeur(), calcule.presence().name())).toList()));
    }

    private Map<UUID, DenreeIngredientVue> connues(LocataireId locataire, Page<RecetteResumeVue> page) {
        Set<UUID> identifiants = page.elements().stream().flatMap(recette -> recette.denrees().stream()).collect(Collectors.toSet());
        return identifiants.isEmpty() ? Map.of() : denrees.denrees(locataire, identifiants);
    }
}
