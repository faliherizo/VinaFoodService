package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.menu.application.port.VariantesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.VariantesMetsRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.GabaritMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Variantes servables des mets d'un repas (VF-89, EF-02) : les gabarits parmi 1 à {@value ChoixRepas#MAXIMUM} mets, avec leurs
 * composantes substituables nommées, lus sur la version active (ADR 0003). Un mets qui n'est pas un gabarit est absent.
 */
public class VariantesMetsGestionnaire {

    public static final String SELECTION_INVALIDE = "menu.variantes.selection-invalide";

    private final VariantesMenu variantes;

    public VariantesMetsGestionnaire(VariantesMenu variantes) {
        this.variantes = variantes;
    }

    /** @throws ValidationEchouee sur {@code recetteId} pour aucun mets, plus de huit, ou un identifiant absent */
    @LectureComposeeBornee(borne = "1 à 8 mets")
    public List<GabaritMetsVue> traiter(VariantesMetsRequete requete) {
        List<UUID> recettes = requete.recettes();
        if (recettes.isEmpty() || recettes.size() > ChoixRepas.MAXIMUM || recettes.stream().anyMatch(Objects::isNull)) {
            throw ValidationEchouee.surLeChamp("recetteId", SELECTION_INVALIDE);
        }
        return variantes.gabarits(requete.locataire(), recettes.stream().map(RecetteId::new).collect(Collectors.toSet())).values().stream()
                .sorted(Comparator.comparingInt(gabarit -> recettes.indexOf(gabarit.recetteId()))).toList();
    }
}
