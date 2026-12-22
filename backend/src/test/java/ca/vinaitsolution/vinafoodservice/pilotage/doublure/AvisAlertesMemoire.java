package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AvisAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerteId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LectureAvis;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Avis en mémoire (VF-50) : un seul par clé et destinataire ; la lecture garde sa première date, comme en base. */
public final class AvisAlertesMemoire implements AvisAlertesRepository, AvisAlertesLecture {

    private final Map<LocataireId, List<AvisAlerte>> parTenant = new HashMap<>();

    @Override
    public List<AvisAlerte> emettre(LocataireId locataire, List<AvisAlerte> avis) {
        List<AvisAlerte> duTenant = parTenant.computeIfAbsent(locataire, cle -> new ArrayList<>());
        List<AvisAlerte> ajoutes = new ArrayList<>();
        for (AvisAlerte emis : avis) {
            if (duTenant.stream().noneMatch(present -> present.objet().cle().equals(emis.objet().cle())
                    && present.destinataire().equals(emis.destinataire()))) {
                duTenant.add(emis);
                ajoutes.add(emis);
            }
        }
        return List.copyOf(ajoutes);
    }

    @Override
    public LectureAvis marquerLu(LocataireId locataire, AvisAlerteId avis, String destinataire, Instant le) {
        List<AvisAlerte> duTenant = parTenant.getOrDefault(locataire, new ArrayList<>());
        for (int rang = 0; rang < duTenant.size(); rang++) {
            AvisAlerte present = duTenant.get(rang);
            if (present.id().equals(avis.valeur()) && present.destinataire().equals(destinataire)) {
                if (present.estLu()) {
                    return LectureAvis.DEJA_LU;
                }
                duTenant.set(rang, present.lu(le));
                return LectureAvis.LU;
            }
        }
        return LectureAvis.INTROUVABLE;
    }

    @Override
    public Page<AvisAlerte> avis(LocataireId locataire, String destinataire, Pagination pagination) {
        List<AvisAlerte> siens = siens(locataire, destinataire).stream()
                .sorted(Comparator.comparing(AvisAlerte::emisLe).reversed().thenComparing(AvisAlerte::id)).toList();
        int debut = (int) Math.min(siens.size(), (long) pagination.decalage());
        return new Page<>(siens.subList(debut, Math.min(siens.size(), debut + pagination.taille())), pagination.page(), pagination.taille(),
                siens.size());
    }

    @Override
    public long nonLus(LocataireId locataire, String destinataire) {
        return siens(locataire, destinataire).stream().filter(avis -> !avis.estLu()).count();
    }

    @Override
    public Set<String> avisees(LocataireId locataire, String destinataire, Set<String> cles) {
        if (cles.size() > CLES_MAX) {
            throw new IllegalArgumentException("au plus " + CLES_MAX + " clés d'alerte par lecture : " + cles.size());
        }
        return siens(locataire, destinataire).stream().map(avis -> avis.objet().cle()).filter(cles::contains).collect(Collectors.toSet());
    }

    private List<AvisAlerte> siens(LocataireId locataire, String destinataire) {
        return parTenant.getOrDefault(locataire, List.of()).stream().filter(avis -> avis.destinataire().equals(destinataire)).toList();
    }
}
