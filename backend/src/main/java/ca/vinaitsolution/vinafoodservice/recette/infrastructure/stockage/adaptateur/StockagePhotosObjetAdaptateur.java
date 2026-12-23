package ca.vinaitsolution.vinafoodservice.recette.infrastructure.stockage.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.StockagePhotos;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.stockage.CleStockage;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.util.List;
import java.util.Optional;

/**
 * Photographies dans un seau S3 privé (exploitation, ADR 0117) : chiffrement au repos par la clé KMS par défaut du seau, région
 * canadienne. Le retrait d'un objet absent est sans effet, comme le veut S3 ; le retrait du tenant parcourt son préfixe par lots
 * de 1 000 clés, la limite d'une suppression groupée. Une suppression groupée répond 200 même quand des clés sont refusées : ces
 * refus, rendus clé par clé, font échouer le retrait du tenant, pour que sa destruction s'annule et se reprenne.
 */
public class StockagePhotosObjetAdaptateur implements StockagePhotos {

    private final S3Client client;
    private final String seau;

    public StockagePhotosObjetAdaptateur(S3Client client, String seau) {
        this.client = client;
        this.seau = seau;
    }

    @Override
    public void deposer(LocataireId locataire, ReferencePhoto photo, ImageNormalisee image) {
        client.putObject(depot -> depot.bucket(seau).key(CleStockage.de(locataire, photo)).contentType(image.format().typeMedia()),
                RequestBody.fromBytes(image.octets()));
    }

    @Override
    public Optional<byte[]> lire(LocataireId locataire, ReferencePhoto photo) {
        try {
            return Optional.of(client.getObjectAsBytes(lecture -> lecture.bucket(seau).key(CleStockage.de(locataire, photo)))
                    .asByteArray());
        } catch (NoSuchKeyException absent) {
            return Optional.empty();
        }
    }

    @Override
    public void retirer(LocataireId locataire, ReferencePhoto photo) {
        client.deleteObject(retrait -> retrait.bucket(seau).key(CleStockage.de(locataire, photo)));
    }

    @Override
    public void retirerTout(LocataireId locataire) {
        client.listObjectsV2Paginator(liste -> liste.bucket(seau).prefix(CleStockage.prefixe(locataire))).stream()
                .map(page -> page.contents().stream().map(S3Object::key).map(cle -> ObjectIdentifier.builder().key(cle).build()).toList())
                .filter(cles -> !cles.isEmpty())
                .forEach(this::retirerLot);
    }

    private void retirerLot(List<ObjectIdentifier> cles) {
        DeleteObjectsResponse reponse = client.deleteObjects(retrait -> retrait.bucket(seau)
                .delete(Delete.builder().objects(cles).quiet(true).build()));
        // errors() rend une liste vide, jamais null, quand la réponse n'en porte aucune.
        if (!reponse.errors().isEmpty()) {
            throw S3Exception.builder().message(reponse.errors().size() + " photographies non retirées, première cause : "
                    + reponse.errors().getFirst().code()).build();
        }
    }
}
