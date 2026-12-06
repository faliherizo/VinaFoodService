package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.production.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PortionsServies;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PortionServieVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.production.application.port.PortionsServiesPubliees;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/** Couche anticorruption vers la production (port publié {@link PortionsServiesPubliees}, VF-17) : rien n'est enregistré. */
@Component
public class PortionsServiesAdaptateur implements PortionsServies {

    private final PortionsServiesPubliees portions;

    public PortionsServiesAdaptateur(PortionsServiesPubliees portions) {
        this.portions = portions;
    }

    @Override
    public List<PortionServieVue> servies(LocataireId locataire, Demande demande) {
        PortionsServiesPubliees.Demande publiee = new PortionsServiesPubliees.Demande(demande.site().valeur(), demande.du(),
                demande.au(), demande.typesRepas().stream().map(TypeRepasId::valeur).collect(Collectors.toSet()));
        return portions.servies(locataire, publiee).stream().map(portion -> new PortionServieVue(portion.jour(),
                new TypeRepasId(portion.typeRepasId()), new RecetteId(portion.recetteId()), portion.servies())).toList();
    }
}
