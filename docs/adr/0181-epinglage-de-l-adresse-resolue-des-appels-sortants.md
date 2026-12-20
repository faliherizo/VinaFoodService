# ADR 0181 — Épinglage de l'adresse résolue des appels sortants

- **Statut :** Accepté · **Date :** 2026-12-20 · **Story :** [VF-53](../stories/VF-53.md) · **Exigences :** EF-09, EF-37, ENF-11
- **Complète :** [ADR 0157](0157-connecteurs-fournisseurs-strategies-secrets-au-coffre-ssrf-et-envoi-differe.md) (SSRF des
  connecteurs fournisseurs)

## Contexte

Les connecteurs fournisseurs (ADR 0157) appellent une adresse `https://` dont l'hôte figure dans la liste d'hôtes autorisés du
tenant ; toute adresse résolue interne (boucle locale, privée, lien local, multidiffusion, CGNAT, ULA) est refusée. Jusqu'ici,
`ClientHttpEchanges` résolvait l'hôte pour le contrôler, puis le client HTTP du JDK le **résolvait une seconde fois** pour se
connecter. Un serveur DNS hostile à durée de vie nulle pouvait rendre une adresse publique au contrôle et une adresse interne à la
connexion (réassociation DNS, TOCTOU) : le risque résiduel inscrit dans les conséquences de l'ADR 0157.

L'adresse contrôlée doit être celle à laquelle on se connecte, sans perdre la vérification TLS par nom d'hôte (SNI, certificat),
ni l'en-tête `Host` attendu par le fournisseur.

## Options

1. **Client du JDK sur l'adresse IP littérale** : remplacer l'hôte de l'URI par l'adresse contrôlée et poser l'en-tête `Host`.
   Écartée : `Host` est un en-tête restreint du client du JDK (refusé sans la propriété système globale
   `jdk.httpclient.allowRestrictedHeaders`) ; le certificat serait vérifié contre l'adresse IP, ce qui exige un
   `SSLParameters`/`SNIHostName` personnalisé, donc `javax.net.ssl` hors du module `annuaire`, interdit par ArchUnit.
2. **Fournisseur de résolution du JDK** (`InetAddressResolverProvider`, SPI de Java 18) qui contrôle chaque résolution.
   Écartée : la SPI est **globale** à la JVM (elle s'appliquerait à la base, à Keycloak, à l'annuaire), chargée par le chargeur
   système, que le jar exécutable de Spring Boot ne voit pas.
3. **Apache HttpClient 5, résolveur DNS par client** (`DnsResolver` du gestionnaire de connexions). **Retenue.**

## Décision

- `ClientHttpEchanges` repose sur Apache HttpClient 5 (`httpclient5`, version gérée par Spring Boot). Son gestionnaire de
  connexions reçoit un `ResolveurControle` : il résout l'hôte **une seule fois**, refuse la connexion si une des adresses est
  interne (`AdresseInterne`, traduite en `ADRESSE_REFUSEE`) et rend **ces mêmes adresses**, auxquelles HttpClient se connecte
  directement. Aucune seconde résolution n'a lieu entre le contrôle et la connexion.
- TLS par `DefaultClientTlsStrategy` : la poignée de main porte le nom d'hôte (SNI) et le certificat est vérifié contre lui ;
  l'en-tête `Host` reste celui de l'URI.
- Mêmes réglages qu'avant : délais de connexion et de réponse, réponse bornée, aucune redirection, aucune reprise automatique, ni
  témoin ni mise en cache d'authentification. `reseau-interne-admis` (essais seulement) désactive le seul contrôle d'adresse.
- Le résolveur et la stratégie TLS sont injectables : l'essai `doitSeConnecterALAdresseControleeSansSuivreUneSecondeResolutionInterne`
  simule un DNS qui rend une adresse publique (simulée) puis une adresse interne, et prouve que la connexion suit la première et
  qu'une seule résolution a eu lieu.

## Conséquences

- **Positives** : le risque résiduel de réassociation DNS de l'ADR 0157 est levé ; le contrôle reste propre à `integration`,
  sans propriété système ni effet sur les autres clients de la JVM.
- **Négatives** :
  - nouvelle dépendance d'exécution (`httpclient5`, `httpcore5`), à suivre dans l'audit des dépendances ;
  - sa présence au classpath peut faire préférer Apache par la détection automatique des clients `RestClient`/`RestTemplate` de
    Spring Boot (le décodeur de jetons Nimbus construit son propre `RestTemplate`) : comportement à surveiller aux montées de version ;
  - ne jamais activer la journalisation `DEBUG` des en-têtes ou du fil (`org.apache.hc.client5.http.wire`,
    `org.apache.hc.client5.http.headers`) : elle écrirait les secrets d'authentification des connecteurs ;
  - une connexion conservée dans le groupe est réutilisée sur l'adresse contrôlée à son ouverture, jamais sur une nouvelle
    résolution ; la liste d'hôtes du tenant est, elle, revérifiée à chaque appel.
