package ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.referentiel.application.port.CatalogueLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.LireCatalogueRequete;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueVue;

import java.util.Optional;

/** Version courante d'un catalogue : la lecture reste possible pendant qu'un autre utilisateur l'édite (EF-03). */
public class LireCatalogueGestionnaire {

    private final CatalogueLecture lecture;

    public LireCatalogueGestionnaire(CatalogueLecture lecture) {
        this.lecture = lecture;
    }

    public Optional<CatalogueVue> traiter(LireCatalogueRequete requete) {
        return lecture.catalogue(requete.locataire(), requete.catalogue());
    }
}
