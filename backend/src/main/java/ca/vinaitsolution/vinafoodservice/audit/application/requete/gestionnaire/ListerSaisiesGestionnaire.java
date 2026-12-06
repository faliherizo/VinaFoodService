package ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.audit.application.port.TracesSaisiesLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.ListerSaisiesRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.service.AuteursSaisies;
import ca.vinaitsolution.vinafoodservice.audit.application.validator.PeriodeJournalValidation;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.TraceSaisieVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.PermissionAudit;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Journal des saisies du tenant (EF-62, maquette 24) : filtré et paginé côté serveur, limité aux sites où le lecteur détient
 * {@code audit.saisies.lire} (une saisie sans site n'est lue que sur tout le tenant). L'auteur n'est nommé qu'à qui détient
 * {@code audit.saisies.identifier} sur tout le tenant ; sinon il est réduit aux rôles qu'il porte (aucune donnée personnelle).
 */
public class ListerSaisiesGestionnaire {

    private final TracesSaisiesLecture lecture;
    private final PorteeUtilisateur portee;
    private final AuteursSaisies auteurs;

    public ListerSaisiesGestionnaire(TracesSaisiesLecture lecture, PorteeUtilisateur portee, AuteursSaisies auteurs) {
        this.lecture = Objects.requireNonNull(lecture, "lecture");
        this.portee = Objects.requireNonNull(portee, "portee");
        this.auteurs = Objects.requireNonNull(auteurs, "auteurs");
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee si la période est invalide */
    public Page<TraceSaisieVue> traiter(ListerSaisiesRequete requete) {
        PeriodeJournalValidation.controler(requete.criteres().debut(), requete.criteres().fin());
        Optional<Set<UUID>> sites = portee.installationsAutorisees(PermissionAudit.SAISIES_LIRE.code());
        Page<TraceSaisie> page = lecture.lister(requete.locataire(), requete.criteres().limitesA(sites), requete.pagination());
        Set<Acteur> presents = page.elements().stream().map(trace -> trace.signature().auteur()).collect(Collectors.toSet());
        if (portee.installationsAutorisees(PermissionAudit.SAISIES_IDENTIFIER.code()).isEmpty()) {
            Map<Acteur, Optional<String>> noms = new HashMap<>();
            presents.forEach(auteur -> noms.put(auteur, auteurs.annuaire().nomAffiche(requete.locataire(), auteur)));
            return page.convertir(trace -> new TraceSaisieVue(trace, noms.get(trace.signature().auteur()), List.of()));
        }
        Map<Acteur, List<String>> roles = roles(requete.locataire(), presents);
        return page.convertir(trace -> new TraceSaisieVue(trace, Optional.empty(),
                roles.getOrDefault(trace.signature().auteur(), List.of())));
    }

    private Map<Acteur, List<String>> roles(LocataireId locataire, Set<Acteur> presents) {
        return auteurs.roles().roles(locataire, presents);
    }
}
