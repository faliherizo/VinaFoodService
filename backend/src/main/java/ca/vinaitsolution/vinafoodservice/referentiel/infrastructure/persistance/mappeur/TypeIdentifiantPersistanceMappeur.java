package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.TypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Activation;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CaracteresVisibles;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeTypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.DefinitionTypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Libelles;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.PorteeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.RegleValidation;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Sensibilite;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.TypeIdentifiantId;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.enregistrement.TypeIdentifiantEnregistrement;

import java.util.Optional;

/** Enregistrement ⇄ agrégat. */
public final class TypeIdentifiantPersistanceMappeur {

    private TypeIdentifiantPersistanceMappeur() {
    }

    public static TypeIdentifiantEnregistrement enregistrement(TypeIdentifiant type) {
        DefinitionTypeIdentifiant definition = type.definition();
        return new TypeIdentifiantEnregistrement(type.id().valeur(), type.locataire().valeur(),
                definition.code().valeur(), definition.libelles().parLangue(), definition.portee().name(),
                definition.regle().algorithme(), definition.regle().parametre().orElse(null),
                definition.sensibilite().name(), definition.caracteresVisibles().valeur(), definition.estUnique(),
                definition.exigeMotifDemasquage(), type.activation().estActif(),
                type.activation().justification().map(Justification::texte).orElse(null));
    }

    public static TypeIdentifiant agregat(TypeIdentifiantEnregistrement ligne) {
        DefinitionTypeIdentifiant definition = new DefinitionTypeIdentifiant(new CodeTypeIdentifiant(ligne.code()),
                new Libelles(ligne.libelles()), PorteeIdentifiant.valueOf(ligne.portee()),
                new RegleValidation(ligne.algorithmeValidation(), Optional.ofNullable(ligne.parametreValidation())),
                Sensibilite.valueOf(ligne.sensibilite()), new CaracteresVisibles(ligne.caracteresVisibles()),
                ligne.estUnique(), ligne.exigeMotifDemasquage());
        Activation activation = new Activation(ligne.estActif(),
                Optional.ofNullable(ligne.justificationActivation()).map(Justification::new));
        return new TypeIdentifiant(new TypeIdentifiantId(ligne.id()), new LocataireId(ligne.locataireId()), definition,
                activation);
    }
}
