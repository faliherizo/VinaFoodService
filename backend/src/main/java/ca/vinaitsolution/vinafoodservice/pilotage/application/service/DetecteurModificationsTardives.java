package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SaisiePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Modifications tardives (EF-63) : une saisie faite dans les jours examinés plus de N jours après le jour qu'elle concerne — elle
 * change des données que des analyses ont déjà lues. Facteurs : jour concerné, instant de la saisie, délai, seuil, s'il s'agit d'une
 * correction (une saisie antérieure de la même donnée est lue), valeur, rôles de l'auteur.
 */
public class DetecteurModificationsTardives implements DetecteurAnomalies {

    private final SaisiesPilotage saisies;
    private final ObjetsSaisis objets;
    private final AuteursAnomalies auteurs;

    public DetecteurModificationsTardives(SaisiesPilotage saisies, ObjetsSaisis objets, AuteursAnomalies auteurs) {
        this.saisies = Objects.requireNonNull(saisies, "saisies");
        this.objets = Objects.requireNonNull(objets, "objets");
        this.auteurs = Objects.requireNonNull(auteurs, "auteurs");
    }

    @Override
    public String code() {
        return "modifications-tardives";
    }

    @Override
    public TypeAnomalie type() {
        return TypeAnomalie.MODIFICATION_TARDIVE;
    }

    @Override
    public Set<String> permissions() {
        return Set.of();
    }

    @Override
    public List<Anomalie> detecter(ContexteDetection contexte) {
        FenetreDetection fenetre = contexte.fenetre();
        List<SaisiePilotageVue> lues = saisies.saisies(contexte.locataire(), new CriteresSaisiesPilotage(contexte.site().id(),
                fenetre.debutDu(fenetre.depuis()), fenetre.maintenant().plusMillis(1)));
        Set<String> dejaSaisies = new HashSet<>();
        List<Tardive> tardives = lues.stream().filter(saisie -> NatureObjetAnomalie.deLaSaisie(saisie.nature()).isPresent())
                .flatMap(saisie -> {
                    boolean estCorrection = !dejaSaisies.add(saisie.nature() + "#" + saisie.objet());
                    return saisie.jour().map(jour -> new Tardive(saisie, ChronoUnit.DAYS.between(jour, fenetre.jourDe(saisie.le())),
                            estCorrection)).filter(tardive -> tardive.delai() > contexte.reglage().seuil()).stream();
                }).toList();
        if (tardives.isEmpty()) {
            return List.of();
        }
        Map<Acteur, List<String>> roles = auteurs.lire(contexte.locataire(), tardives.stream().map(tardive -> tardive.saisie().auteur())
                .collect(Collectors.toSet()));
        Map<UUID, String> libelles = objets.libelles(contexte.locataire());
        return tardives.stream().map(tardive -> anomalie(contexte, tardive, roles, libelles)).toList();
    }

    /** Saisie tardive, son délai en jours et si elle corrige une saisie antérieure. */
    private record Tardive(SaisiePilotageVue saisie, long delai, boolean estCorrection) {
    }

    private Anomalie anomalie(ContexteDetection contexte, Tardive tardive, Map<Acteur, List<String>> roles, Map<UUID, String> libelles) {
        SaisiePilotageVue saisie = tardive.saisie();
        FacteursAnomalie facteurs = new FacteursAnomalie().texte("JOUR_CONCERNE", saisie.jour().orElseThrow().toString())
                .texte("SAISIE_LE", saisie.le().toString()).entier("DELAI_JOURS", tardive.delai())
                .entier("SEUIL_JOURS", contexte.reglage().seuil()).texte("CORRECTION", Boolean.toString(tardive.estCorrection()));
        saisie.valeur().ifPresent(valeur -> facteurs.nombre("VALEUR", valeur));
        String rolesJoints = AuteursAnomalies.joints(List.of(saisie.auteur()), roles);
        if (!rolesJoints.isEmpty()) {
            facteurs.texte("ROLES_AUTEURS", rolesJoints);
        }
        NatureObjetAnomalie nature = NatureObjetAnomalie.deLaSaisie(saisie.nature()).orElseThrow();
        return new Anomalie(new Anomalie.Constat(type(), PolitiqueGraviteAnomalies.tardive(tardive.delai(), contexte.reglage().seuil()),
                saisie.le().toString()), contexte.site().id(), ObjetsSaisis.objet(nature, saisie.objet(), libelles),
                saisie.jour().orElseThrow(), facteurs.liste(), nature.faussees());
    }
}
