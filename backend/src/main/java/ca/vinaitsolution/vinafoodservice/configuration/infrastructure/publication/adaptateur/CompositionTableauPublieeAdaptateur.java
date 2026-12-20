package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.port.CompositionTableauPubliee;
import ca.vinaitsolution.vinafoodservice.configuration.application.service.CompositionDuProfil;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.CompositionRetenueVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.CompositionTableauPublieeVue;
import org.springframework.stereotype.Component;

/** Composition publiée du tableau de bord d'une personne : profil de ses rôles, composition du tenant ou du code (VF-52). */
@Component
public class CompositionTableauPublieeAdaptateur implements CompositionTableauPubliee {

    private final CompositionDuProfil compositions;

    public CompositionTableauPublieeAdaptateur(CompositionDuProfil compositions) {
        this.compositions = compositions;
    }

    @Override
    public CompositionTableauPublieeVue composition(LocataireId locataire, Acteur acteur) {
        CompositionRetenueVue retenue = compositions.de(locataire, acteur);
        return new CompositionTableauPublieeVue(retenue.profil(), retenue.indicateurs().stream().map(Enum::name).toList());
    }
}
