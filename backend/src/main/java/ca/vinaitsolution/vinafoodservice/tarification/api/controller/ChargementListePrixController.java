package ca.vinaitsolution.vinafoodservice.tarification.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ListePrixChargeeReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.mappeur.TarificationMappeur;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.ChargerListePrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.ChargerListePrixGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Chargement d'une liste de prix en CSV (EF-09) : corps brut {@code text/csv}, fournisseur et date d'entrée en vigueur en
 * paramètres. Le corps n'est lu que jusqu'à la taille admise plus un octet : un fichier plus gros est refusé par le lecteur sans être
 * chargé en mémoire.
 */
@RestController
public class ChargementListePrixController {

    static final String CSV = "text/csv";
    /** Taille admise par le lecteur de fichiers (1 Mio), plus un octet pour qu'il refuse un fichier plus gros. */
    static final int OCTETS_LUS = 1_048_576 + 1;

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ChargerListePrixGestionnaire chargement;

    public ChargementListePrixController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                         ChargerListePrixGestionnaire chargement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.chargement = chargement;
    }

    @PostMapping(path = ListesPrixController.LISTES, consumes = CSV)
    @Operation(operationId = "chargerListePrix", summary = "Liste de prix d'un fournisseur en CSV (code_produit;prix), en vigueur à "
            + "une date ; une ligne en erreur rejette la liste entière, une variation au-delà du seuil la met en quarantaine (EF-09) ; deux chargements du même fournisseur se succèdent, "
            + "409 tarification.liste.chargement-en-cours au-delà de 15 s d'attente (VF-03c)")
    public ResponseEntity<ListePrixChargeeReponse> chargerListePrix(@RequestParam(required = false) UUID fournisseurId,
                                                                    @RequestParam(required = false)
                                                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate enVigueurLe,
                                                                    InputStream corps) throws IOException {
        ListePrixChargeeReponse chargee = TarificationMappeur.chargee(chargement.traiter(new ChargerListePrixCommande(
                contexte.locataireId(), new ChargerListePrixCommande.Saisie(Optional.ofNullable(fournisseurId),
                Optional.ofNullable(enVigueurLe), corps.readNBytes(OCTETS_LUS)), utilisateur.acteur())));
        return ResponseEntity.created(URI.create(ListesPrixController.LISTES + "/" + chargee.id())).body(chargee);
    }
}
