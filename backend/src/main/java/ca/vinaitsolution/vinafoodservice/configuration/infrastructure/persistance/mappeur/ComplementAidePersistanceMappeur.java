package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ComplementAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.BlocAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.CleEcran;
import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa.ComplementAideJpa;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Complément d'aide ⇄ entité JPA (MT-11) : blocs en JSON (type, texte ou libellé et adresse), par langue. */
@Component
public class ComplementAidePersistanceMappeur {

    private static final TypeReference<Map<String, List<BlocJson>>> BLOCS = new TypeReference<>() {
    };

    private final JsonMapper json;

    public ComplementAidePersistanceMappeur(JsonMapper json) {
        this.json = json;
    }

    /** Forme stockée d'un bloc. */
    record BlocJson(String type, String texte, String libelle, String adresse) {

        static BlocJson de(BlocAide bloc) {
            return switch (bloc) {
                case BlocAide.Paragraphe paragraphe -> new BlocJson(paragraphe.type(), paragraphe.texte(), null, null);
                case BlocAide.Lien lien -> new BlocJson(lien.type(), null, lien.libelle(), lien.adresse());
            };
        }

        /** Un type stocké inconnu est une corruption des données, signalée comme telle (jamais un paragraphe vide deviné). */
        BlocAide bloc() {
            return switch (String.valueOf(type)) {
                case BlocAide.PARAGRAPHE -> new BlocAide.Paragraphe(texte);
                case BlocAide.LIEN -> new BlocAide.Lien(libelle, adresse);
                default -> throw new IllegalStateException("Type de bloc d'aide stocké inconnu : " + type);
            };
        }
    }

    public String blocs(ComplementAide complement) {
        Map<String, List<BlocJson>> parLangue = new TreeMap<>();
        complement.blocs().forEach((langue, blocs) -> parLangue.put(langue, blocs.stream().map(BlocJson::de).toList()));
        return json.writeValueAsString(parLangue);
    }

    public ComplementAide complement(LocataireId locataire, ComplementAideJpa jpa) {
        Map<String, List<BlocAide>> blocs = json.readValue(jpa.blocs(), BLOCS).entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey, entree -> entree.getValue().stream().map(BlocJson::bloc).toList()));
        return new ComplementAide(locataire, new CleEcran(jpa.cleEcran()), blocs);
    }
}
