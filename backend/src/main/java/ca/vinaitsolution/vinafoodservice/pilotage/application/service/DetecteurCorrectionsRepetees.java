package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SaisiePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueCorrectionsRepetees;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Corrections répétées (EF-63) : une même donnée saisie au moins seuil + 1 fois dans une fenêtre de T heures, la dernière saisie de
 * la rafale tombant dans les jours examinés. Facteurs : corrections, seuil, fenêtre, première et dernière saisie, valeurs
 * successives, nombre d'auteurs et leurs rôles.
 */
public class DetecteurCorrectionsRepetees implements DetecteurAnomalies {

    static final String FLECHE = " → ";

    private final SaisiesPilotage saisies;
    private final AuteursAnomalies auteurs;

    public DetecteurCorrectionsRepetees(SaisiesPilotage saisies, AuteursAnomalies auteurs) {
        this.saisies = Objects.requireNonNull(saisies, "saisies");
        this.auteurs = Objects.requireNonNull(auteurs, "auteurs");
    }

    @Override
    public String code() {
        return "corrections-repetees";
    }

    @Override
    public TypeAnomalie type() {
        return TypeAnomalie.CORRECTIONS_REPETEES;
    }

    @Override
    public Set<String> permissions() {
        return Set.of();
    }

    /** Rafale suspecte d'une donnée d'un site et ses saisies. */
    private record Suspecte(UUID site, NatureObjetAnomalie nature, String cle, PolitiqueCorrectionsRepetees.Rafale rafale,
                            List<SaisiePilotageVue> saisies) {
    }

    @Override
    public List<Anomalie> detecter(ContexteDetection contexte) {
        Duration fenetre = Duration.ofHours(contexte.reglage().fenetre());
        Instant examineDepuis = contexte.fenetre().debutDu(contexte.fenetre().depuis());
        Map<UUID, List<SaisiePilotageVue>> lues = saisies.saisies(contexte.locataire(), new CriteresSaisiesPilotage(contexte.identifiants(),
                examineDepuis.minus(fenetre), contexte.fenetre().maintenant().plusMillis(1)));
        List<Suspecte> suspectes = new ArrayList<>();
        contexte.sites().forEach(site -> suspectes.addAll(suspectes(site.id(), lues.getOrDefault(site.id(), List.of()),
                new Rafales(fenetre, examineDepuis, contexte.reglage().seuil()))));
        if (suspectes.isEmpty()) {
            return List.of();
        }
        Map<Acteur, List<String>> roles = auteurs.lire(contexte.locataire(), suspectes.stream()
                .flatMap(suspecte -> suspecte.saisies().stream().map(SaisiePilotageVue::auteur)).collect(Collectors.toSet()));
        Map<UUID, String> libelles = contexte.references().libelles();
        return suspectes.stream().map(suspecte -> anomalie(contexte, suspecte, roles, libelles)).toList();
    }

    /** Fenêtre d'une rafale, début des jours examinés et seuil de corrections. */
    private record Rafales(Duration fenetre, Instant examineDepuis, int seuil) {
    }

    private static List<Suspecte> suspectes(UUID site, List<SaisiePilotageVue> lues, Rafales rafales) {
        Map<String, List<SaisiePilotageVue>> parDonnee = lues.stream().filter(saisie -> NatureObjetAnomalie.deLaSaisie(saisie.nature())
                .isPresent()).collect(Collectors.groupingBy(saisie -> saisie.nature() + "#" + saisie.objet(), LinkedHashMap::new,
                Collectors.toList()));
        List<Suspecte> suspectes = new ArrayList<>();
        parDonnee.values().forEach(donnee -> PolitiqueCorrectionsRepetees.rafale(donnee.stream().map(SaisiePilotageVue::le).toList(),
                        rafales.fenetre(), rafales.seuil()).filter(rafale -> !rafale.derniere().isBefore(rafales.examineDepuis()))
                .ifPresent(rafale -> suspectes.add(new Suspecte(site, NatureObjetAnomalie.deLaSaisie(donnee.getFirst().nature())
                        .orElseThrow(), donnee.getFirst().objet(), rafale, dansLaRafale(donnee, rafale)))));
        return suspectes;
    }

    private static List<SaisiePilotageVue> dansLaRafale(List<SaisiePilotageVue> donnee, PolitiqueCorrectionsRepetees.Rafale rafale) {
        return donnee.stream().filter(saisie -> !saisie.le().isBefore(rafale.premiere()) && !saisie.le().isAfter(rafale.derniere()))
                .toList();
    }

    private Anomalie anomalie(ContexteDetection contexte, Suspecte suspecte, Map<Acteur, List<String>> roles,
                              Map<UUID, String> libelles) {
        PolitiqueCorrectionsRepetees.Rafale rafale = suspecte.rafale();
        List<SaisiePilotageVue> rafaleSaisies = suspecte.saisies();
        Set<Acteur> lesAuteurs = rafaleSaisies.stream().map(SaisiePilotageVue::auteur).collect(Collectors.toSet());
        FacteursAnomalie facteurs = new FacteursAnomalie().entier("CORRECTIONS", rafale.corrections())
                .entier("SEUIL_CORRECTIONS", contexte.reglage().seuil()).entier("FENETRE_HEURES", contexte.reglage().fenetre())
                .texte("PREMIERE_SAISIE", rafale.premiere().toString()).texte("DERNIERE_SAISIE", rafale.derniere().toString());
        String valeurs = rafaleSaisies.stream().map(SaisiePilotageVue::valeur).flatMap(Optional::stream)
                .map(valeur -> valeur.stripTrailingZeros().toPlainString()).collect(Collectors.joining(FLECHE));
        if (!valeurs.isEmpty()) {
            facteurs.texte("VALEURS", valeurs);
        }
        facteurs.entier("AUTEURS", lesAuteurs.size());
        String rolesJoints = AuteursAnomalies.joints(lesAuteurs, roles);
        if (!rolesJoints.isEmpty()) {
            facteurs.texte("ROLES_AUTEURS", rolesJoints);
        }
        SaisiePilotageVue derniere = rafaleSaisies.getLast();
        return new Anomalie(new Anomalie.Constat(type(), PolitiqueCorrectionsRepetees.gravite(rafale, contexte.reglage().seuil()),
                rafale.premiere().toString()), suspecte.site(), ObjetsSaisis.objet(suspecte.nature(), suspecte.cle(), libelles),
                derniere.jour().orElseGet(() -> contexte.fenetre().jourDe(derniere.le())), facteurs.liste(),
                suspecte.nature().faussees());
    }
}
