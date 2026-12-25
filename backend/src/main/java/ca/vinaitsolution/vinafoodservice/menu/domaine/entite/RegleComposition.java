package ca.vinaitsolution.vinafoodservice.menu.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleFigee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeSiteId;

import java.util.Objects;
import java.util.Optional;

/**
 * Règle de composition du tenant (ADR 0119) : une stratégie offerte par le logiciel, ses paramètres, sa sévérité et son activation ;
 * versionnée (ADR 0040). Une règle se désactive, elle ne se supprime pas ; elle vaut pour tous les sites ou pour un type de site (VF-90).
 */
public record RegleComposition(RegleId id, LocataireId locataire, Definition definition, Revision revision) {

    /** Au plus autant de règles par tenant. */
    public static final int PLAFOND = 30;

    /**
     * Ce que le tenant choisit : stratégie, paramètres (déjà vérifiés pour elle), sévérité, active ou non, et portée (un type de site
     * du tenant, VF-90 ; absente : tous les sites).
     */
    public record Definition(CodeStrategie strategie, ParametresRegle parametres, Severite severite, boolean estActive,
                             Optional<TypeSiteId> portee) {

        public Definition {
            Objects.requireNonNull(strategie, "strategie");
            Objects.requireNonNull(parametres, "parametres");
            Objects.requireNonNull(severite, "severite");
            Objects.requireNonNull(portee, "portee");
        }

        /** Règle qui vaut pour tous les sites. */
        public Definition(CodeStrategie strategie, ParametresRegle parametres, Severite severite, boolean estActive) {
            this(strategie, parametres, severite, estActive, Optional.empty());
        }
    }

    public RegleComposition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(revision, "revision");
    }

    /** Nouvelle règle, à la version 0, créée par cet auteur à cet instant. */
    public static RegleComposition creer(RegleId id, LocataireId locataire, Definition definition, Acte creation) {
        return new RegleComposition(id, locataire, definition, Revision.initiale(creation.par(), creation.le()));
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée */
    public RegleComposition modifier(Definition nouvelle, Modification modification) {
        return new RegleComposition(id, locataire, nouvelle, revision.succeder(modification));
    }

    /** La règle telle qu'un cycle approuvé la fige (VF-90) : son contenu et sa version courante. */
    public RegleFigee figee() {
        return new RegleFigee(appliquee(), revision.version().numero());
    }

    /** La règle telle que le contrôle d'un cycle l'applique. */
    public RegleAppliquee appliquee() {
        return new RegleAppliquee(id, definition.strategie(), definition.parametres(), definition.severite(), definition.portee());
    }
}
