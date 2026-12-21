package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Profils;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Étantdonné;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Canal courriel des avis d'alertes (VF-59, ADR 0186). Jeu : {@code canal-avis.json}. L'adresse nominative d'une personne est celle
 * de son compte local, que seule l'administration ouvre (VF-30) : l'étape la pose par la connexion du propriétaire. Aucune route ne
 * publie la boîte d'envoi d'une personne : l'étape qui vérifie le résumé préparé la lit de même.
 */
public class EtapesCanalAvis {

    private final Monde monde;
    private final Profils profils;

    public EtapesCanalAvis(Monde monde, Profils profils) {
        this.monde = monde;
        this.profils = profils;
    }

    @Étantdonné("{texte} a un compte local à l'adresse {texte}")
    public void compteLocal(String profil, String adresse) {
        profils.jeton(profil);
        int ouverts = ContexteBdd.base().sql("""
                INSERT INTO identite.compte_local (locataire_id, utilisateur_id, courriel)
                SELECT locataire_id, id, :c FROM identite.utilisateur WHERE locataire_id = :t AND sujet = :s
                """).param("c", adresse).param("t", monde.locataire()).param("s", profils.sujet(profil)).update();
        assertThat(ouverts).as("compte local de « %s »", profil).isEqualTo(1);
    }

    @Alors("un seul résumé par courriel est préparé, pour {texte} en {texte}")
    public void unResume(String adresse, String langue) {
        assertThat(resumes()).containsExactly(Map.of("destinataire", adresse, "langue", langue));
    }

    @Alors("aucun résumé par courriel n'est préparé")
    public void aucunResume() {
        assertThat(resumes()).isEmpty();
    }

    private List<Map<String, Object>> resumes() {
        return ContexteBdd.base().sql("SELECT destinataire, langue FROM notification.notification WHERE locataire_id = :t "
                + "AND type = 'AVIS_ALERTES'").param("t", monde.locataire()).query().listOfRows();
    }
}
