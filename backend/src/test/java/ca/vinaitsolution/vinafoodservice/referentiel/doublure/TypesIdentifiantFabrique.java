package ca.vinaitsolution.vinafoodservice.referentiel.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.TypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CaracteresVisibles;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeTypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.DefinitionTypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Libelles;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.PorteeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.RegleValidation;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Sensibilite;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.TypeIdentifiantId;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Fabrique de données de test : types d'identifiant typiques (NAS, matricule d'employé). */
public final class TypesIdentifiantFabrique {

    private TypesIdentifiantFabrique() {
    }

    public static DefinitionTypeIdentifiant nas() {
        return new DefinitionTypeIdentifiant(new CodeTypeIdentifiant("NAS"), new Libelles(Map.of("fr-CA", "NAS")),
                PorteeIdentifiant.LOCATAIRE, new RegleValidation("LUHN", Optional.empty()), Sensibilite.ELEVEE,
                new CaracteresVisibles(3), true, true);
    }

    public static DefinitionTypeIdentifiant matricule() {
        return new DefinitionTypeIdentifiant(new CodeTypeIdentifiant("MATRICULE"), new Libelles(Map.of("fr-CA", "MATRICULE")),
                PorteeIdentifiant.LOCATAIRE, new RegleValidation("MOTIF", Optional.of("[A-Z]{4}[0-9]{8}")),
                Sensibilite.MODEREE, new CaracteresVisibles(3), true, false);
    }

    public static TypeIdentifiant type(LocataireId locataire, DefinitionTypeIdentifiant definition) {
        return TypeIdentifiant.creer(new TypeIdentifiantId(UUID.randomUUID()), locataire, definition);
    }

    public static LocataireId nouveauLocataire() {
        return new LocataireId(UUID.randomUUID());
    }
}
