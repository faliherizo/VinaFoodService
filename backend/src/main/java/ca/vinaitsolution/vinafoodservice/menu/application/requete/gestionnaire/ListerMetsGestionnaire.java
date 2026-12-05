package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ClassementsLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerMetsRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ClassementVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsClasseVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Mets du bottin par page, avec leurs familles et la version de leur classement (VF-08, CA-2). */
public class ListerMetsGestionnaire {

    private final MetsMenu mets;
    private final ClassementsLecture classements;

    public ListerMetsGestionnaire(MetsMenu mets, ClassementsLecture classements) {
        this.mets = mets;
        this.classements = classements;
    }

    public Page<MetsClasseVue> traiter(ListerMetsRequete requete) {
        Page<MetsVue> page = mets.mets(requete.locataire(), requete.typePlat(), requete.pagination());
        Set<RecetteId> lus = page.elements().stream().map(vue -> new RecetteId(vue.id())).collect(Collectors.toSet());
        Map<UUID, ClassementVue> classes = classements.familles(requete.locataire(), lus).stream()
                .collect(Collectors.toMap(ClassementVue::recetteId, Function.identity()));
        return page.convertir(vue -> Optional.ofNullable(classes.get(vue.id()))
                .map(classement -> new MetsClasseVue(vue, classement.familles(), classement.version()))
                .orElseGet(() -> new MetsClasseVue(vue, Set.of(), 0)));
    }
}
