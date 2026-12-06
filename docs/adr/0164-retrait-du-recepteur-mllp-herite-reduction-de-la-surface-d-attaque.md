# ADR 0164 — Retrait du récepteur MLLP hérité : réduction de la surface d'attaque

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-35](../stories/VF-35.md) · **Exigences :** ENF-24, ENF-28
- **Complète :** [ADR 0100](0100-socle-repris-de-vinamedic.md) (socle repris de VinaMedic, modules de santé retirés)

## Contexte

L'ADR 0100 a retiré du code les modules de santé de la plateforme d'origine, dont l'intégration HL7 (`integration.infrastructure.mllp`,
dépôt HL7 sortant d'`intervention`). La revue de VF-36 et la préparation de l'essai d'intrusion (VF-35) ont relevé qu'il en restait
la **surface** sans le code :

- `docker-compose.yml` déclarait un écouteur MLLP de démonstration (variables `VINAFOOD_INTEGRATION_MLLP_*`), publiait le port
  `127.0.0.1:25763` et le passait aux E2E ;
- l'image de l'API exposait le port 2575 ;
- Terraform créait un répartiteur réseau (NLB) public en TLS sur le port 6661, son groupe cible, une règle d'entrée du groupe de
  sécurité des tâches par plage de l'établissement (`cidr_etablissement`), les sondes de santé, une sortie `adresse_mllp`, une
  alarme « cibles saines » et deux invariants de test ;
- les règles d'alerte Prometheus citaient deux métriques MLLP, que l'essai d'alerte tolérait comme « créées au premier message » ;
- la règle ArchUnit des sockets nommait deux paquets disparus comme exceptions permises ;
- la suite d'intrusion gardait une famille `06-mllp` et l'outillage e2e un client MLLP, tous deux sans appelant.

Le graphe du dépôt (GitNexus, `cypher` sur les noms contenant « mllp ») ne trouve aucune classe Java, aucun bean ni aucune propriété
liée : rien n'écoute le port 2575 dans l'API. Le NLB, lui, serait bien créé et ouvert : un point d'entrée public vers un port sans
service, que toute future réintroduction d'un écouteur rendrait aussitôt joignable.

## Options

1. **Laisser la configuration et documenter** : aucun risque de régression, mais un répartiteur public facturé, une règle de pare-feu
   et des invariants qui protègent un service inexistant ; l'essai d'intrusion devrait éprouver un port vide.
2. **Tout retirer** (configuration, infrastructure, alertes, règles d'essai, suite d'intrusion, outillage e2e).
3. Retirer la configuration locale seulement et garder l'infrastructure pour une intégration future.

## Décision

**Option 2.** VinaFoodService n'a pas d'intégration HL7 (CLAUDE.md : modules de santé exclus) ; ses échanges entrants passent par des
routes HTTPS authentifiées (avis de livraison signés, ADR 0158 ; SCIM, ADR 0111). Le seul point d'entrée réseau public est l'ALB
HTTPS derrière le WAF.

- La règle ArchUnit 6 ter devient `socketsConfinesALAnnuaire` : seul le client LDAPS de l'annuaire (ADR 0045) peut employer
  `java.net.Socket`, `ServerSocket` ou `javax.net` ; tout nouvel écouteur exigera un ADR.
- Les clés de message `integration.message.*` et `intervention.depot.*` héritées restent : elles ne sont lues par aucun code et
  relèvent du nettoyage des messages hérités (VF-36), sans effet sur la surface d'attaque.

## Conséquences

- (+) Un répartiteur public, une règle d'entrée et un port en moins ; la surface exposée se réduit à l'ALB HTTPS.
- (+) Le refus par défaut des sockets s'applique à tout le code sauf l'annuaire.
- (−) Une intégration HL7 future devra réintroduire son écouteur, son répartiteur et ses invariants, avec un ADR et sa famille
  d'essais d'intrusion.
- Vérifié : `terraform validate` et `terraform test` (43 invariants), essais `ArchitectureTest` et `AlertesPrometheusTest`.
