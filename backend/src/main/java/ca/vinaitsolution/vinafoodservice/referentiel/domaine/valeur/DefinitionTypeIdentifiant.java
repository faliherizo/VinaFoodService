package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import java.util.Objects;

/** Paramètres d'un type d'identifiant fixés par l'administrateur du tenant (EF-024). */
public record DefinitionTypeIdentifiant(CodeTypeIdentifiant code, Libelles libelles, PorteeIdentifiant portee,
                                        RegleValidation regle, Sensibilite sensibilite,
                                        CaracteresVisibles caracteresVisibles, boolean estUnique,
                                        boolean exigeMotifDemasquage) {

    public DefinitionTypeIdentifiant {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(libelles, "libelles");
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(regle, "regle");
        Objects.requireNonNull(sensibilite, "sensibilite");
        Objects.requireNonNull(caracteresVisibles, "caracteresVisibles");
    }
}
