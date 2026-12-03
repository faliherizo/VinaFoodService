package ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.CompleterRubriquesCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RubriquesVue;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.EvenementSecurite;
import ca.vinaitsolution.vinafoodservice.incident.domaine.exception.EvenementIntrouvable;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.EvenementSecuriteRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.EvenementSecuriteId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.Rubriques;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.TexteRubrique;

/** Complète les six rubriques au fil de l'enquête (ST-12 a, règle 4) ; un événement clos est refusé ; mise à jour journalisée. */
public class CompleterRubriquesGestionnaire {

    static final String RUBRIQUES_INVALIDES = "incident.rubriques-invalides";

    private final EvenementSecuriteRepository evenements;

    public CompleterRubriquesGestionnaire(EvenementSecuriteRepository evenements) {
        this.evenements = evenements;
    }

    @ModificationConfiguration(domaine = "incident.evenement.completer", objet = "evenement")
    public void traiter(CompleterRubriquesCommande commande) {
        Rubriques completees = rubriques(commande.rubriques());
        EvenementSecurite evenement = evenements.charger(commande.locataire(), new EvenementSecuriteId(commande.evenement()))
                .orElseThrow(EvenementIntrouvable::new);
        evenement.completer(completees);
        evenements.mettreAJour(evenement);
    }

    static Rubriques rubriques(RubriquesVue saisies) {
        if (!estComplete(saisies)) {
            throw ValidationEchouee.surLeChamp("rubriques", RUBRIQUES_INVALIDES);
        }
        return new Rubriques(saisies.renseignementsVises().strip(), saisies.circonstances().strip(), new Rubriques.Periode(
                saisies.periodeDebut(), saisies.periodeFin()), saisies.priseConnaissance(), new Rubriques.Personnes(
                saisies.personnesConcernees(), saisies.personnesAuQuebec()), saisies.mesures().strip());
    }

    /** Les six rubriques sont présentes et cohérentes : textes non vides, période dans l'ordre, nombres de personnes plausibles. */
    private static boolean estComplete(RubriquesVue saisies) {
        boolean textes = TexteRubrique.estValide(saisies.renseignementsVises()) && TexteRubrique.estValide(saisies.circonstances())
                && TexteRubrique.estValide(saisies.mesures());
        boolean dates = saisies.periodeDebut() != null && saisies.periodeFin() != null && saisies.priseConnaissance() != null
                && !saisies.periodeFin().isBefore(saisies.periodeDebut());
        boolean personnes = saisies.personnesAuQuebec() >= 0 && saisies.personnesAuQuebec() <= saisies.personnesConcernees();
        return textes && dates && personnes;
    }
}
