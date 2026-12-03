package ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.SaisieChampVue;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ChampFormulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ContraintesChamp;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.TypeChamp;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.VersionFormulaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Champs d'une version (MT-06 b, règle 1) : chaque champ contrôlé (code, libellé français, type du code, contraintes cohérentes,
 * catalogue du tenant), 1 à 30 champs de codes distincts ; toutes les erreurs ensemble, sur le chemin {@code champs[i].…}.
 */
public class FabriqueChampsGestionnaire {

    static final String NOMBRE_INVALIDE = "configuration.formulaire.champs-nombre-invalide";
    static final String CODE_INVALIDE = "configuration.formulaire.champ-code-invalide";
    static final String CODE_EN_DOUBLE = "configuration.formulaire.champ-code-en-double";
    static final String LIBELLE_REQUIS = "configuration.formulaire.champ-libelle-requis";
    static final String TYPE_INCONNU = "configuration.formulaire.champ-type-inconnu";
    static final String CONTRAINTES_INVALIDES = "configuration.formulaire.champ-contraintes-invalides";
    static final String CATALOGUE_INCONNU = "configuration.formulaire.champ-catalogue-inconnu";
    static final String FRANCAIS = "fr-CA";

    private final ValeursCatalogue catalogues;

    public FabriqueChampsGestionnaire(ValeursCatalogue catalogues) {
        this.catalogues = catalogues;
    }

    public List<ChampFormulaire> champs(LocataireId locataire, List<SaisieChampVue> saisies) {
        if (saisies.isEmpty() || saisies.size() > VersionFormulaire.CHAMPS_MAXIMUM) {
            throw ValidationEchouee.surLeChamp("champs", NOMBRE_INVALIDE);
        }
        List<ErreurChamp> erreurs = new ArrayList<>();
        Set<String> codes = new HashSet<>();
        IntStream.range(0, saisies.size()).forEach(rang -> erreurs.addAll(erreurs(locataire, "champs[" + rang + "].", saisies.get(rang), codes)));
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        return saisies.stream().map(FabriqueChampsGestionnaire::champ).toList();
    }

    private List<ErreurChamp> erreurs(LocataireId locataire, String chemin, SaisieChampVue saisie, Set<String> codes) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        Optional<String> code = saisie.code().filter(ChampFormulaire::estCodeValide);
        if (code.isEmpty()) {
            erreurs.add(new ErreurChamp(chemin + "code", CODE_INVALIDE));
        } else if (!codes.add(code.get())) {
            erreurs.add(new ErreurChamp(chemin + "code", CODE_EN_DOUBLE));
        }
        if (saisie.libelles().getOrDefault(FRANCAIS, "").isBlank()) {
            erreurs.add(new ErreurChamp(chemin + "libelles", LIBELLE_REQUIS));
        }
        Optional<TypeChamp> type = saisie.type().flatMap(TypeChamp::parNom);
        if (type.isEmpty()) {
            erreurs.add(new ErreurChamp(chemin + "type", TYPE_INCONNU));
        } else if (!ChampFormulaire.estCoherent(type.get(), contraintes(saisie))) {
            erreurs.add(new ErreurChamp(chemin + "contraintes", CONTRAINTES_INVALIDES));
        } else if (saisie.catalogue().filter(id -> catalogues.catalogue(locataire, id.toString()).isEmpty()).isPresent()) {
            erreurs.add(new ErreurChamp(chemin + "catalogue", CATALOGUE_INCONNU));
        }
        return erreurs;
    }

    private static ContraintesChamp contraintes(SaisieChampVue saisie) {
        return new ContraintesChamp(saisie.longueurMaximale(), saisie.minimum(), saisie.maximum(), saisie.catalogue());
    }

    private static ChampFormulaire champ(SaisieChampVue saisie) {
        return new ChampFormulaire(saisie.code().orElseThrow(), saisie.libelles(), TypeChamp.parNom(saisie.type().orElseThrow()).orElseThrow(),
                saisie.estObligatoire(), contraintes(saisie));
    }
}
