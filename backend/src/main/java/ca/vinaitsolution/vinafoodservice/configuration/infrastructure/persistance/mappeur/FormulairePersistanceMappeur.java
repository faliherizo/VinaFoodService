package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.Formulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ChampFormulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ContraintesChamp;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.FormulaireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.Signature;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.TypeChamp;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.VersionFormulaire;
import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa.FormulaireJpa;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Formulaire ⇄ enregistrement JPA : libellés et versions sérialisés en JSON (valeurs absentes en {@code null}). */
@Component
public class FormulairePersistanceMappeur {

    /** Champ sérialisé. */
    public record ChampJson(String code, Map<String, String> libelles, String type, boolean estObligatoire, Integer longueurMaximale,
                            BigDecimal minimum, BigDecimal maximum, UUID catalogue) {
    }

    /** Version sérialisée. */
    public record VersionJson(int numero, List<ChampJson> champs, String redigePar, Instant redigeLe, String publiePar, Instant publieLe) {
    }

    private static final TypeReference<List<VersionJson>> VERSIONS = new TypeReference<>() {
    };
    private static final TypeReference<Map<String, String>> LIBELLES = new TypeReference<>() {
    };

    private final JsonMapper json;

    public FormulairePersistanceMappeur(JsonMapper json) {
        this.json = json;
    }

    public FormulaireJpa versJpa(Formulaire formulaire) {
        FormulaireJpa jpa = new FormulaireJpa(formulaire.id().valeur(), formulaire.locataire().valeur(), formulaire.identite().code(),
                json.writeValueAsString(formulaire.libelles()));
        jpa.reviser(versions(formulaire));
        return jpa;
    }

    public String versions(Formulaire formulaire) {
        return json.writeValueAsString(formulaire.versions().stream().map(FormulairePersistanceMappeur::version).toList());
    }

    public Formulaire formulaire(LocataireId locataire, FormulaireJpa jpa) {
        return new Formulaire(new Formulaire.Identite(new FormulaireId(jpa.id()), locataire, jpa.code()), json.readValue(jpa.libelles(), LIBELLES),
                json.readValue(jpa.versions(), VERSIONS).stream().map(FormulairePersistanceMappeur::version).toList());
    }

    private static VersionJson version(VersionFormulaire version) {
        return new VersionJson(version.numero(), version.champs().stream().map(champ -> new ChampJson(champ.code(), champ.libelles(),
                champ.type().name(), champ.estObligatoire(), champ.contraintes().longueurMaximale().orElse(null),
                champ.contraintes().minimum().orElse(null), champ.contraintes().maximum().orElse(null),
                champ.contraintes().catalogue().orElse(null))).toList(), version.redaction().acteur().sujet(), version.redaction().le(),
                version.publication().map(signature -> signature.acteur().sujet()).orElse(null),
                version.publication().map(Signature::le).orElse(null));
    }

    private static VersionFormulaire version(VersionJson json) {
        Optional<Signature> publication = Optional.ofNullable(json.publiePar()).map(sujet -> new Signature(new Acteur(sujet), json.publieLe()));
        return new VersionFormulaire(json.numero(), json.champs().stream().map(champ -> new ChampFormulaire(champ.code(), champ.libelles(),
                TypeChamp.valueOf(champ.type()), champ.estObligatoire(), new ContraintesChamp(Optional.ofNullable(champ.longueurMaximale()),
                Optional.ofNullable(champ.minimum()), Optional.ofNullable(champ.maximum()), Optional.ofNullable(champ.catalogue())))).toList(),
                new Signature(new Acteur(json.redigePar()), json.redigeLe()), publication);
    }
}
