package ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.CatalogueLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.ResoudreCodeRequete;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.SystemeSource;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Traduit un code source (MT-04, CA-4). « Sans correspondance » n'est pas une erreur : l'intégration (ST-01) place alors le
 * message en exception (UI-23). Un catalogue d'un autre tenant est indiscernable d'un code inconnu (CA-8).
 */
public class ResoudreCodeGestionnaire {

    private final CatalogueLecture lecture;
    private final Horloge horloge;

    public ResoudreCodeGestionnaire(CatalogueLecture lecture, Horloge horloge) {
        this.lecture = lecture;
        this.horloge = horloge;
    }

    public Optional<ValeurCatalogueVue> traiter(ResoudreCodeRequete requete) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SystemeSource> systeme = erreurs.champ(() -> new SystemeSource(requete.systemeSource()));
        Optional<CodeCatalogue> catalogue = erreurs.champ(() -> CodeCatalogue.duChamp("catalogue", requete.catalogue()));
        Optional<CodeSource> code = erreurs.champ(() -> new CodeSource(requete.codeSource()));
        erreurs.verifier();
        LocalDate jour = requete.date().orElseGet(horloge::aujourdhui);
        return lecture.resoudre(requete.locataire(), catalogue.orElseThrow(),
                new Correspondance.Origine(systeme.orElseThrow(), code.orElseThrow()), jour);
    }
}
