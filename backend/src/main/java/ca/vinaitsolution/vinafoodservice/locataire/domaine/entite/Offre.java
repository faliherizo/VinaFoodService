package ca.vinaitsolution.vinafoodservice.locataire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.OffreEnUsage;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DefinitionOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TarifOffre;

import java.util.Objects;

/**
 * Offre du catalogue de la plateforme (MT-10 b). Invariant : la composition d'une offre attribuée ne change plus ; son nom, son
 * quota et son plafond restent modifiables, avec effet immédiat pour les tenants qui l'ont. Le tarif (MT-10 c) ne fixe de prix de
 * module que pour les modules optionnels de l'offre.
 */
public final class Offre {

    static final String MODULE_NON_OPTIONNEL = "locataire.tarif.module-non-optionnel";

    private final OffreId id;
    private final CodeOffre code;
    private DefinitionOffre definition;
    private TarifOffre tarif;

    public Offre(OffreId id, CodeOffre code, DefinitionOffre definition, TarifOffre tarif) {
        this.id = Objects.requireNonNull(id, "id");
        this.code = Objects.requireNonNull(code, "code");
        this.definition = Objects.requireNonNull(definition, "definition");
        this.tarif = Objects.requireNonNull(tarif, "tarif");
    }

    /** Offre nouvelle, non encore tarifée (gratuite). */
    public Offre(OffreId id, CodeOffre code, DefinitionOffre definition) {
        this(id, code, definition, TarifOffre.GRATUIT);
    }

    public void modifier(DefinitionOffre nouvelle, boolean estAttribuee) {
        if (estAttribuee && !nouvelle.composition().equals(definition.composition())) {
            throw new OffreEnUsage();
        }
        definition = nouvelle;
        tarif = tarif.restreintA(nouvelle.composition().optionnels());
    }

    /** Fixe le tarif ; un prix de module ne vaut que pour un module optionnel de l'offre. */
    public void tarifer(TarifOffre nouveau) {
        if (!definition.composition().optionnels().containsAll(nouveau.modules().keySet())) {
            throw ValidationEchouee.surLeChamp("prixModules", MODULE_NON_OPTIONNEL);
        }
        tarif = nouveau;
    }

    public TarifOffre tarif() {
        return tarif;
    }

    public OffreId id() {
        return id;
    }

    public CodeOffre code() {
        return code;
    }

    public DefinitionOffre definition() {
        return definition;
    }
}
