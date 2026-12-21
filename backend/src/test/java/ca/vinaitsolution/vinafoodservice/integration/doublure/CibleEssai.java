package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ColonneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.OptionsRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Cible de reprise d'essai : une ligne (code, nom) dont le nom est requis ; un code déjà écrit reste inchangé. Elle garde ce
 * qu'elle a écrit, par tenant, pour vérifier qu'une validation n'écrit rien et qu'un rejeu ne duplique rien.
 */
public class CibleEssai implements CibleReprise {

    public static final String TYPE = "essai";
    /** Rang de la cible d'essai dont les données se datent (VF-64). */
    public static final int RANG_DATE = 3;
    public static final String NOM_REQUIS = "essai.nom.requis";

    private final String type;
    private final int rang;
    private final Set<List<Object>> ecrits = new HashSet<>();
    private final List<String> journal = new ArrayList<>();

    public CibleEssai() {
        this(TYPE, 1);
    }

    public CibleEssai(String type, int rang) {
        this.type = type;
        this.rang = rang;
    }

    @Override
    public GabaritRepriseVue gabarit() {
        return new GabaritRepriseVue(type, rang, List.of(new ColonneRepriseVue("code", "code", true),
                new ColonneRepriseVue("nom", "name", true)), "code", rang == RANG_DATE);
    }

    @Override
    public List<VerdictRepriseVue> valider(LocataireId locataire, List<LigneRepriseVue> lignes, OptionsRepriseVue options) {
        return lignes.stream().map(ligne -> verdict(locataire, ligne)).toList();
    }

    @Override
    public List<VerdictRepriseVue> appliquer(LocataireId locataire, List<LigneRepriseVue> lignes, OptionsRepriseVue options, Acteur auteur) {
        return lignes.stream().map(ligne -> {
            VerdictRepriseVue verdict = verdict(locataire, ligne);
            if (verdict.statut() != VerdictRepriseVue.Statut.A_APPLIQUER) {
                return verdict;
            }
            ecrits.add(List.of(locataire, verdict.cle()));
            journal.add(verdict.cle() + (options.activer() ? " active" : "")
                    + options.dateOuverture().map(jour -> " ouvert le " + jour).orElse("") + " par " + auteur.sujet());
            return VerdictRepriseVue.appliquee(verdict.numero(), verdict.cle());
        }).toList();
    }

    /** Écritures faites, dans l'ordre : clé, activation, auteur. */
    public List<String> journal() {
        return List.copyOf(journal);
    }

    private VerdictRepriseVue verdict(LocataireId locataire, LigneRepriseVue ligne) {
        List<ErreurRepriseVue> erreurs = new ArrayList<>(ligne.erreursLecture());
        if (ligne.valeur("nom").isBlank()) {
            erreurs.add(ErreurRepriseVue.surLaColonne("nom", NOM_REQUIS));
        }
        String cle = ligne.valeur("code");
        return VerdictRepriseVue.selon(ligne.numero(), cle, erreurs, ecrits.contains(List.of(locataire, cle))
                ? VerdictRepriseVue.Statut.INCHANGEE : VerdictRepriseVue.Statut.A_APPLIQUER);
    }
}
