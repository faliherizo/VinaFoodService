package ca.vinaitsolution.vinafoodservice.referentiel.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.CreerTypeIdentifiantCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.politique.PolitiquesValidationIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CaracteresVisibles;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeTypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.DefinitionTypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Libelles;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.PorteeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.RegleValidation;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Sensibilite;

import java.util.Arrays;
import java.util.Optional;

/** Valide la demande de création en une passe et rend la définition prête pour l'agrégat (toutes les erreurs à la fois). */
public class CreerTypeIdentifiantValidator {

    static final String REQUIS = "commun.validation.requis";
    static final String VALEUR_INCONNUE = "commun.validation.valeur-inconnue";
    static final String ALGORITHME_INCONNU = "referentiel.type-identifiant.algorithme-inconnu";
    static final String PARAMETRE_INVALIDE = "referentiel.type-identifiant.parametre-invalide";

    private final PolitiquesValidationIdentifiant politiques;

    public CreerTypeIdentifiantValidator(PolitiquesValidationIdentifiant politiques) {
        this.politiques = politiques;
    }

    public DefinitionTypeIdentifiant valider(CreerTypeIdentifiantCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeTypeIdentifiant> code = erreurs.champ(() -> new CodeTypeIdentifiant(commande.code()));
        Optional<Libelles> libelles = erreurs.champ(() -> new Libelles(commande.libelles()));
        Optional<PorteeIdentifiant> portee = erreurs.champ(() -> enumeration(PorteeIdentifiant.class,
                commande.portee(), "portee"));
        Optional<Sensibilite> sensibilite = erreurs.champ(() -> enumeration(Sensibilite.class,
                commande.sensibilite(), "sensibilite"));
        Optional<CaracteresVisibles> visibles = erreurs.champ(() -> new CaracteresVisibles(commande
                .caracteresVisibles().orElseThrow(() -> ValidationEchouee.surLeChamp("caracteresVisibles", REQUIS))));
        Optional<RegleValidation> regle = erreurs.champ(() -> regle(commande));
        erreurs.verifier();
        return new DefinitionTypeIdentifiant(code.orElseThrow(), libelles.orElseThrow(), portee.orElseThrow(),
                regle.orElseThrow(), sensibilite.orElseThrow(), visibles.orElseThrow(), commande.estUnique(),
                commande.exigeMotifDemasquage());
    }

    private RegleValidation regle(CreerTypeIdentifiantCommande commande) {
        String algorithme = String.valueOf(commande.algorithmeValidation());
        boolean parametreAccepte = politiques.parCode(algorithme)
                .orElseThrow(() -> ValidationEchouee.surLeChamp("algorithmeValidation", ALGORITHME_INCONNU))
                .accepteParametre(commande.parametreValidation());
        if (!parametreAccepte) {
            throw ValidationEchouee.surLeChamp("parametreValidation", PARAMETRE_INVALIDE);
        }
        return new RegleValidation(algorithme, commande.parametreValidation());
    }

    private static <E extends Enum<E>> E enumeration(Class<E> type, String valeur, String champ) {
        return Arrays.stream(type.getEnumConstants())
                .filter(constante -> constante.name().equals(valeur))
                .findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp(champ, VALEUR_INCONNUE));
    }
}
