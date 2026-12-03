package ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.retention.application.requete.LireDureesRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.CategorieVue;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DureesVue;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.DureesRetentionRepository;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.DureesRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Durées fixées, catégories proposées avec leur famille et leurs bornes (MT-08 b, règle 1 ; MT-08 c, règles 1 et 2). */
public class LireDureesGestionnaire {

    private final DureesRetentionRepository politiques;

    public LireDureesGestionnaire(DureesRetentionRepository politiques) {
        this.politiques = politiques;
    }

    public Optional<DureesVue> traiter(LireDureesRequete requete) {
        DureesRetention politique = politiques.charger(requete.locataire());
        return Optional.of(new DureesVue(parNom(politique.durees()), parNom(politique.archivages()),
                Arrays.stream(CategorieRetention.values()).map(c -> new CategorieVue(c.name(), c.famille().name(), c.famille().estProtegee(),
                        new CategorieVue.Bornes(c.minimum(), c.maximum()))).toList(),
                new CategorieVue.Bornes(CategorieRetention.ARCHIVAGE_MINIMUM, CategorieRetention.ARCHIVAGE_MAXIMUM)));
    }

    private static Map<String, Integer> parNom(Map<CategorieRetention, Integer> jours) {
        return jours.entrySet().stream().collect(Collectors.toMap(entree -> entree.getKey().name(), Map.Entry::getValue));
    }
}
