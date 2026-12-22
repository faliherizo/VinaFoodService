package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.enregistrement.TypeIdentifiantEnregistrement;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.CatalogueJpa;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.TypeIdentifiantJpa;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/** Entité JPA ⇄ enregistrement d'un type d'identifiant ; les libellés JSON passent par Jackson. */
@Component
public class TypeIdentifiantJpaMappeur {

    private static final TypeReference<Map<String, String>> LIBELLES = new TypeReference<>() {
    };

    private final JsonMapper json;

    public TypeIdentifiantJpaMappeur(JsonMapper json) {
        this.json = json;
    }

    public TypeIdentifiantEnregistrement enregistrement(TypeIdentifiantJpa jpa) {
        TypeIdentifiantJpa.Designation designation = jpa.designation();
        TypeIdentifiantJpa.Regles regles = jpa.regles();
        TypeIdentifiantJpa.Usage usage = jpa.usage();
        return new TypeIdentifiantEnregistrement(jpa.cle().id(), jpa.cle().locataireId(), designation.code(),
                json.readValue(designation.libelles(), LIBELLES), designation.portee(), regles.algorithmeValidation(),
                regles.parametreValidation(), regles.sensibilite(), regles.caracteresVisibles(), usage.estUnique(),
                usage.exigeMotifDemasquage(), usage.estActif(), usage.justificationActivation());
    }

    public TypeIdentifiantJpa jpa(TypeIdentifiantEnregistrement ligne) {
        return new TypeIdentifiantJpa(new CatalogueJpa.Cle(ligne.locataireId(), ligne.id()),
                new TypeIdentifiantJpa.Designation(ligne.code(), json.writeValueAsString(ligne.libelles()), ligne.portee()),
                new TypeIdentifiantJpa.Regles(ligne.algorithmeValidation(), ligne.parametreValidation(), ligne.sensibilite(),
                        ligne.caracteresVisibles()),
                new TypeIdentifiantJpa.Usage(ligne.estUnique(), ligne.exigeMotifDemasquage(), ligne.estActif(),
                        ligne.justificationActivation()));
    }
}
