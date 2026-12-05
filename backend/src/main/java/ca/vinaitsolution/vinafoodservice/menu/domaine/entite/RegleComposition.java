package ca.vinaitsolution.vinafoodservice.menu.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Validation;

import java.util.Objects;

/**
 * Règle de composition du tenant (ADR 0119) : une stratégie offerte par le logiciel, ses paramètres, sa sévérité et son activation ;
 * versionnée (ADR 0040). Une règle se désactive, elle ne se supprime pas.
 */
public record RegleComposition(RegleId id, LocataireId locataire, Definition definition, Revision revision) {

    /** Au plus autant de règles par tenant. */
    public static final int PLAFOND = 30;

    /** Ce que le tenant choisit : stratégie, paramètres (déjà vérifiés pour elle), sévérité, active ou non. */
    public record Definition(CodeStrategie strategie, ParametresRegle parametres, Severite severite, boolean estActive) {

        public Definition {
            Objects.requireNonNull(strategie, "strategie");
            Objects.requireNonNull(parametres, "parametres");
            Objects.requireNonNull(severite, "severite");
        }
    }

    public RegleComposition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(revision, "revision");
    }

    /** Nouvelle règle, à la version 0, créée par cet auteur à cet instant. */
    public static RegleComposition creer(RegleId id, LocataireId locataire, Definition definition, Validation.Evenement creation) {
        return new RegleComposition(id, locataire, definition, Revision.initiale(creation.par(), creation.le()));
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée */
    public RegleComposition modifier(Definition nouvelle, Modification modification) {
        return new RegleComposition(id, locataire, nouvelle, revision.succeder(modification));
    }

    /** La règle telle que le contrôle d'un cycle l'applique. */
    public RegleAppliquee appliquee() {
        return new RegleAppliquee(id, definition.strategie(), definition.parametres(), definition.severite());
    }
}
