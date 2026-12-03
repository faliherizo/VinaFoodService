package ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.referentiel.application.critere.CriteresLectureCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.CatalogueLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.ListerValeursCatalogueRequete;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CatalogueIntrouvable;

/** Valeurs d'un catalogue ; un catalogue d'un autre tenant répond 404, pas une page vide (CA-8). */
public class ListerValeursCatalogueGestionnaire {

    private final CatalogueLecture lecture;
    private final Horloge horloge;

    public ListerValeursCatalogueGestionnaire(CatalogueLecture lecture, Horloge horloge) {
        this.lecture = lecture;
        this.horloge = horloge;
    }

    public Page<ValeurCatalogueVue> traiter(ListerValeursCatalogueRequete requete) {
        lecture.catalogue(requete.locataire(), requete.catalogue()).orElseThrow(CatalogueIntrouvable::new);
        return lecture.valeurs(requete.locataire(),
                new CriteresLectureCatalogue(requete.catalogue(), requete.enVigueurLe(), horloge.aujourdhui()),
                requete.pagination());
    }
}
