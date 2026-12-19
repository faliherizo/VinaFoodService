package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SaisiePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueCloture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Modifications après clôture (EF-63, VF-39) : une saisie faite dans les jours examinés sur un jour dont la période (son mois) était
 * déjà close — N jours après la fin du mois, délai du tenant. Facteurs : jour concerné, clôture de sa période, instant de la saisie,
 * délai de clôture, valeur, rôles de l'auteur.
 */
public class DetecteurModificationsApresCloture implements DetecteurAnomalies {

    private final SaisiesPilotage saisies;
    private final AuteursAnomalies auteurs;

    public DetecteurModificationsApresCloture(SaisiesPilotage saisies, AuteursAnomalies auteurs) {
        this.saisies = Objects.requireNonNull(saisies, "saisies");
        this.auteurs = Objects.requireNonNull(auteurs, "auteurs");
    }

    @Override
    public String code() {
        return "modifications-apres-cloture";
    }

    @Override
    public TypeAnomalie type() {
        return TypeAnomalie.MODIFICATION_APRES_CLOTURE;
    }

    @Override
    public Set<String> permissions() {
        return Set.of();
    }

    /** Saisie après clôture d'un site et le jour concerné. */
    private record Apres(UUID site, SaisiePilotageVue saisie, LocalDate jour) {
    }

    @Override
    public List<Anomalie> detecter(ContexteDetection contexte) {
        FenetreDetection fenetre = contexte.fenetre();
        Map<UUID, List<SaisiePilotageVue>> lues = saisies.saisies(contexte.locataire(), new CriteresSaisiesPilotage(contexte.identifiants(),
                fenetre.debutDu(fenetre.depuis()), fenetre.maintenant().plusMillis(1)));
        int delai = contexte.reglage().seuil();
        List<Apres> apres = contexte.sites().stream().flatMap(site -> lues.getOrDefault(site.id(), List.of()).stream()
                .filter(saisie -> NatureObjetAnomalie.deLaSaisie(saisie.nature()).isPresent())
                .flatMap(saisie -> saisie.jour().filter(jour -> PolitiqueCloture.estApresCloture(jour, fenetre.jourDe(saisie.le()), delai))
                        .map(jour -> new Apres(site.id(), saisie, jour)).stream())).toList();
        if (apres.isEmpty()) {
            return List.of();
        }
        Map<Acteur, List<String>> roles = auteurs.lire(contexte.locataire(), apres.stream().map(une -> une.saisie().auteur())
                .collect(Collectors.toSet()));
        return apres.stream().map(une -> anomalie(contexte, une, roles)).toList();
    }

    private Anomalie anomalie(ContexteDetection contexte, Apres apres, Map<Acteur, List<String>> roles) {
        SaisiePilotageVue saisie = apres.saisie();
        int delai = contexte.reglage().seuil();
        FacteursAnomalie facteurs = new FacteursAnomalie().texte("JOUR_CONCERNE", apres.jour().toString())
                .texte("CLOTURE_LE", PolitiqueCloture.cloture(apres.jour(), delai).toString()).texte("SAISIE_LE", saisie.le().toString())
                .entier("DELAI_CLOTURE_JOURS", delai);
        saisie.valeur().ifPresent(valeur -> facteurs.nombre("VALEUR", valeur));
        String rolesJoints = AuteursAnomalies.joints(List.of(saisie.auteur()), roles);
        if (!rolesJoints.isEmpty()) {
            facteurs.texte("ROLES_AUTEURS", rolesJoints);
        }
        NatureObjetAnomalie nature = NatureObjetAnomalie.deLaSaisie(saisie.nature()).orElseThrow();
        return new Anomalie(new Anomalie.Constat(type(), PolitiqueGraviteAnomalies.apresCloture(), saisie.le().toString()),
                apres.site(), ObjetsSaisis.objet(nature, saisie.objet(), contexte.references().libelles()), apres.jour(),
                facteurs.liste(), nature.faussees());
    }
}
