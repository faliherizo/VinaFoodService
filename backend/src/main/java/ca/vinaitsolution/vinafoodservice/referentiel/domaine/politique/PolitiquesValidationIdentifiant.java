package ca.vinaitsolution.vinafoodservice.referentiel.domaine.politique;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Registre des politiques disponibles, indexé par code : le seul endroit où une politique est rendue sélectionnable. */
public final class PolitiquesValidationIdentifiant {

    private final Map<String, PolitiqueValidationIdentifiant> parCode;

    public PolitiquesValidationIdentifiant(List<PolitiqueValidationIdentifiant> politiques) {
        this.parCode = politiques.stream()
                .collect(Collectors.toUnmodifiableMap(PolitiqueValidationIdentifiant::code, Function.identity()));
    }

    public static PolitiquesValidationIdentifiant disponibles() {
        return new PolitiquesValidationIdentifiant(List.of(new PolitiqueSansValidation(), new PolitiqueLuhn(),
                new PolitiqueMotif()));
    }

    public Optional<PolitiqueValidationIdentifiant> parCode(String code) {
        return Optional.ofNullable(parCode.get(code));
    }
}
