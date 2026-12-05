package ca.vinaitsolution.vinafoodservice.cout.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.TypesPlatCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import org.springframework.stereotype.Component;

/** Types de plat vus du coût : les valeurs en vigueur du catalogue que le tenant a désigné pour le bottin. */
@Component
public class TypesPlatCoutAdaptateur implements TypesPlatCout {

    private final ReferencesRecette references;

    public TypesPlatCoutAdaptateur(ReferencesRecette references) {
        this.references = references;
    }

    @Override
    public boolean estEnVigueur(LocataireId locataire, TypePlatId typePlat) {
        return references.enVigueur(locataire, ReferencesRecette.Usage.TYPES_PLAT).contains(typePlat.valeur());
    }
}
