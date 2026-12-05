package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.DefinirRegleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RegleValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RegleEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ParametrageHorsPortee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PlafondReglesAtteint;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.RegleCompositionRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Validation;

/**
 * Crée ou modifie une règle de composition (VF-08, CA-5 ; ADR 0119) ; consigné au journal de configuration. Les règles valent pour
 * tous les sites : il faut configurer sur tout le tenant.
 */
public class DefinirRegleGestionnaire {

    private final RegleCompositionRepository regles;
    private final RegleValidation validation;
    private final Services services;

    /** Services techniques injectés. */
    public record Services(GenerateurIdentifiant generateur, Horloge horloge, PorteeUtilisateur portee) {
    }

    public DefinirRegleGestionnaire(RegleCompositionRepository regles, RegleValidation validation, Services services) {
        this.regles = regles;
        this.validation = validation;
        this.services = services;
    }

    /**
     * @throws ParametrageHorsPortee si {@code menu.configurer} ne vaut pas sur tout le tenant
     * @throws PlafondReglesAtteint    à la création d'une 31<sup>e</sup> règle
     * @throws RegleIntrouvable        pour une règle inconnue ou d'un autre tenant
     */
    @ModificationConfiguration(domaine = "menu.regles.definir")
    public RegleEnregistreeVue traiter(DefinirRegleCommande commande) {
        if (services.portee().installationsAutorisees(PermissionMenu.CONFIGURER.code()).isPresent()) {
            throw new ParametrageHorsPortee();
        }
        RegleComposition.Definition definition = validation.valider(commande.locataire(), commande.saisie());
        RegleComposition enregistree = commande.regle().map(regle -> modifier(commande, regle, definition))
                .orElseGet(() -> creer(commande, definition));
        return new RegleEnregistreeVue(enregistree.id().valeur(), enregistree.revision().version().numero());
    }

    private RegleComposition modifier(DefinirRegleCommande commande, RegleId id, RegleComposition.Definition definition) {
        RegleComposition modifiee = regles.charger(commande.locataire(), id).orElseThrow(RegleIntrouvable::new)
                .modifier(definition, new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant()));
        regles.enregistrer(modifiee, commande.versionLue());
        return modifiee;
    }

    private RegleComposition creer(DefinirRegleCommande commande, RegleComposition.Definition definition) {
        if (regles.nombre(commande.locataire()) >= RegleComposition.PLAFOND) {
            throw new PlafondReglesAtteint();
        }
        RegleComposition creee = RegleComposition.creer(new RegleId(services.generateur().nouveau()), commande.locataire(), definition,
                new Validation.Evenement(commande.auteur(), services.horloge().maintenant()));
        regles.ajouter(creee);
        return creee;
    }
}
