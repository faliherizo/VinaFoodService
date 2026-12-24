package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.PhotosReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BinairePhotoVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.PhotoConstatVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.PhotosReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleAttendu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReceptionCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Réceptions et photos de non-conformité en mémoire, écrites et lues : mêmes refus et mêmes projections que les adaptateurs PostgreSQL
 * (contrats partagés). Une commande a une réception par livraison (VF-91), la dernière fait foi.
 */
public final class ReceptionRepositoryMemoire implements ReceptionRepository, ReceptionLecture, PhotosReceptionRepository,
        PhotosReceptionLecture {

    private final Map<CommandeId, List<Reception>> receptions = new LinkedHashMap<>();
    private final Map<ReceptionId, ReceptionVue.RemboursementVue> demandes = new HashMap<>();
    private final List<PhotoNonConformite> photos = new ArrayList<>();

    @Override
    public void ajouter(Reception reception) {
        List<Reception> livraisons = receptions.computeIfAbsent(reception.entete().origine().commande(), cle -> new ArrayList<>());
        if (livraisons.stream().anyMatch(precedente -> precedente.rang() == reception.rang())) {
            throw new IllegalStateException("Une seule réception par rang de livraison");
        }
        livraisons.add(copie(reception));
    }

    @Override
    public Optional<Reception> charger(LocataireId locataire, CommandeId commande) {
        return derniere(commande).filter(trouvee -> trouvee.locataire().equals(locataire)).map(ReceptionRepositoryMemoire::copie);
    }

    private Optional<Reception> derniere(CommandeId commande) {
        return Optional.ofNullable(receptions.get(commande)).map(List::getLast);
    }

    @Override
    public void enregistrer(Reception reception, VersionAgregat versionLue) {
        List<Reception> livraisons = receptions.get(reception.entete().origine().commande());
        Reception courante = livraisons.getLast();
        if (!courante.revision().version().equals(versionLue)) {
            throw courante.revision().concurrente();
        }
        livraisons.set(livraisons.size() - 1, copie(reception));
        reception.nouvelleAttestation().ifPresent(attestation -> attestation.demande().ifPresent(demande -> demandes.put(reception.id(),
                new ReceptionVue.RemboursementVue(demande.numero().valeur(), demande.montant(), attestation.par().le(), demande.retours()))));
    }

    @Override
    public Optional<ReceptionVue> reception(LocataireId locataire, CommandeId commande) {
        return charger(locataire, commande).map(reception -> vue(reception, receptions.get(commande)));
    }

    private ReceptionVue vue(Reception reception, List<Reception> livraisons) {
        Reception.Entete entete = reception.entete();
        Optional<Map<DenreeId, BigDecimal>> attendues = reception.rang() == 1 ? Optional.empty()
                : Optional.of(entete.articles().stream().collect(Collectors.toMap(ArticleAttendu::denree,
                        article -> article.commande().quantite())));
        List<ReceptionVue.Precedente> precedentes = livraisons.stream().filter(precedente -> precedente.rang() < reception.rang())
                .map(precedente -> new ReceptionVue.Precedente(precedente.rang(), bon(precedente), precedente.suivi().attestee())).toList();
        List<PhotoConstatVue> jointes = photos.stream().filter(photo -> photo.reception().equals(reception.id()))
                .map(photo -> new PhotoConstatVue(photo.id().valeur(), photo.denree().valeur(), photo.fichier().format().typeMedia(),
                        photo.fichier().taille(), photo.depot().le())).toList();
        return new ReceptionVue(reception.id().valeur(), bon(reception),
                new ReceptionVue.Suivi(reception.etat(), reception.revision().version().numero(), entete.commencee(),
                        reception.suivi().attestee()), reception.suivi().constats(), Optional.ofNullable(demandes.get(reception.id())),
                new ReceptionVue.Livraison(reception.rang(), reception.reliquat(), reception.suivi().solde(), attendues, precedentes),
                jointes);
    }

    private static ReceptionVue.Bon bon(Reception reception) {
        return new ReceptionVue.Bon(reception.entete().bon().numero().numero(), reception.entete().bon().livreLe());
    }

    @Override
    public Map<CommandeId, EtatReceptionCommande> etats(LocataireId locataire, Set<CommandeId> commandes) {
        Map<CommandeId, EtatReceptionCommande> etats = new HashMap<>();
        commandes.forEach(commande -> charger(locataire, commande).ifPresent(reception -> etats.put(commande,
                EtatReceptionCommande.de(reception.etat(), reception.reliquat()))));
        return etats;
    }

    @Override
    public int nombre(LocataireId locataire, ReceptionId reception, DenreeId denree) {
        return (int) photos.stream().filter(photo -> photo.locataire().equals(locataire) && photo.reception().equals(reception)
                && photo.denree().equals(denree)).count();
    }

    @Override
    public void ajouter(PhotoNonConformite photo) {
        boolean attestee = receptions.values().stream().flatMap(List::stream)
                .anyMatch(reception -> reception.id().equals(photo.reception()) && reception.etat() == EtatReception.ATTESTEE);
        if (attestee) {
            throw new IllegalStateException("La réception est attestée");
        }
        photos.add(photo);
    }

    @Override
    public Optional<BinairePhotoVue> deLaCommande(LocataireId locataire, CommandeId commande, PhotoId photo) {
        List<Reception> livraisons = receptions.getOrDefault(commande, List.of());
        return photos.stream().filter(jointe -> jointe.id().equals(photo) && jointe.locataire().equals(locataire)
                && livraisons.stream().anyMatch(reception -> reception.id().equals(jointe.reception()))).findFirst()
                .map(BinairePhotoVue::de);
    }

    /** Copie indépendante : l'agrégat relu n'a ni constat, ni attestation, ni solde « nouveaux ». */
    private static Reception copie(Reception reception) {
        return new Reception(reception.id(), reception.locataire(), reception.entete(), reception.suivi());
    }
}
