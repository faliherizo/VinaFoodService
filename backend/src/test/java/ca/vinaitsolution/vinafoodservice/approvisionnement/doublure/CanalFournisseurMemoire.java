package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CanalVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CanalFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CanalFournisseurRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Canaux d'envoi en mémoire : écrits sur la version lue (0 avant le premier réglage), refus concurrent nommant l'auteur courant. */
public final class CanalFournisseurMemoire implements CanalFournisseurRepository, CanalFournisseurLecture {

    private final Map<Map.Entry<LocataireId, FournisseurId>, CanalFournisseur> canaux = new HashMap<>();

    @Override
    public void enregistrer(CanalFournisseur canal, VersionAgregat versionLue) {
        Map.Entry<LocataireId, FournisseurId> cle = Map.entry(canal.locataire(), canal.fournisseur());
        Optional<CanalFournisseur> courant = Optional.ofNullable(canaux.get(cle));
        VersionAgregat version = courant.map(present -> present.revision().version()).orElse(VersionAgregat.INITIALE);
        if (!version.equals(versionLue)) {
            throw courant.map(present -> present.revision().concurrente())
                    .orElseGet(() -> new ModificationConcurrente(Optional.empty(), canal.revision().le()));
        }
        canaux.put(cle, canal);
    }

    @Override
    public Optional<CanalVue> canal(LocataireId locataire, FournisseurId fournisseur) {
        return Optional.ofNullable(canaux.get(Map.entry(locataire, fournisseur)))
                .map(canal -> new CanalVue(canal.courriel().map(AdresseCourriel::valeur), canal.revision().version().numero()));
    }
}
