package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import io.cucumber.java.fr.Étantdonné;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Âge des saisies tracées (VF-83, conservation du journal des saisies). L'instant d'une saisie est celui de la requête qui l'a
 * enregistrée, et aucune route ne le modifie (journal en ajout seul, ADR 0156) : l'étape le recule par la connexion du propriétaire,
 * comme celle qui vieillit les avis d'alertes. La purge elle-même est l'étape « le passage de la purge de conservation a lieu ».
 */
public class EtapesJournalSaisies {

    private final Monde monde;

    public EtapesJournalSaisies(Monde monde) {
        this.monde = monde;
    }

    @Étantdonné("les saisies tracées du tenant ont été faites il y a {texte} jours")
    public void vieillir(String jours) {
        int vieillies = ContexteBdd.base().sql("UPDATE audit.trace_saisie SET saisie_le = saisie_le - make_interval(days => :j) "
                + "WHERE locataire_id = :t").param("j", Integer.parseInt(jours)).param("t", monde.locataire()).update();
        assertThat(vieillies).as("saisies tracées du tenant à vieillir").isPositive();
    }
}
