# ADR 0058 — Durcissement de l'annuaire avant production : ressaisies limitées, mandataires et réseaux d'annuaire exigés

- **Statut :** Accepté · **Date :** 2026-12-02 · **Story :** [VM-06b](../stories/VM-06b.md) · **Exigences :** EF-30 (DV-4.3, DV-4.5),
  EF-33 (DV-4.17) · **Complète :** [ADR 0044](0044-connexion-locale-nat-duree-absolue-garde-demarrage.md),
  [ADR 0045](0045-annuaire-ldaps-direct-et-second-facteur-hors-reseau.md)

## Contexte
La revue de VM-06 a laissé cinq écarts avant la mise en production de l'annuaire et du second facteur :
1. la ressaisie du mot de passe (enrôlement du second facteur, signature d'une note) n'était ni limitée ni comptée : une session
   ouverte pouvait éprouver le mot de passe sans fin ;
2. les mandataires dont Tomcat croit `X-Forwarded-For` avaient une valeur par défaut permissive (boucle locale et réseau des
   conteneurs) : oublier `VINAFOOD_MANDATAIRES_INTERNES` en exploitation laissait n'importe quel poste du réseau privé annoncer une
   adresse de l'établissement — et, par elle, se dispenser du second facteur ;
3. la confiance de `X-Forwarded-For` n'était éprouvée que par MockMvc, qui ne passe pas par la valve de Tomcat ;
4. rien n'empêchait un réseau d'annuaire déclaré de recouvrir la boucle locale, le service de métadonnées de l'hébergeur ou le
   réseau de la plateforme, ce qui rendait la parade SSRF décorative ;
5. l'écart de temps de réponse entre un compte inconnu et un compte inscrit n'était ni mesuré ni nommé.

## Décision
1. **Ressaisies** : quota par personne (`REAUTHENTIFICATION`, tenant + sujet ; 10 par quart d'heure par défaut, 429
   `identite.reauthentification.debit-depasse`), vérifié avant tout calcul ; chaque mot de passe refusé est un **échec du compte**,
   compté sous son verrou — le délai progressif de la connexion (même compteur, mêmes paramètres du tenant) s'applique à la ressaisie,
   et inversement.
2. **Mandataires** : hors des profils `local` et `test`, l'application **refuse de démarrer** sans `VINAFOOD_MANDATAIRES_INTERNES`
   (garde-fou de démarrage, avant tout bean et toute migration). Terraform la pose (sous-réseaux du répartiteur et du client Web) ;
   un test Terraform le vérifie.
3. **Vrai Tomcat** : deux essais sur port aléatoire, par un vrai client HTTP — boucle locale déclarée mandataire : l'adresse annoncée
   est crue ; boucle locale non déclarée (comme en production) : elle est ignorée et le second facteur est exigé.
4. **Réseaux d'annuaire** : hors `local` et `test`, l'application refuse de démarrer si un réseau permis recouvre `127.0.0.0/8`,
   `::1/128`, `169.254.0.0/16` (métadonnées IPv4), `fd00:ec2::/32` (métadonnées IPv6) ou le réseau de la plateforme
   (`VINAFOOD_RESEAU_PLATEFORME`, le VPC, posé par Terraform et alors exigé). Le recouvrement de deux blocs se calcule dans le
   domaine (`PlageReseau.chevauche`).
5. **Écart de temps, nommé** : un compte d'annuaire inconnu coûte une sonde de disponibilité et un hachage Argon2id factice ; un compte
   inscrit, une recherche, une liaison et la lecture des groupes en LDAPS. L'écart, de l'ordre de quelques allers-retours réseau, révèle
   au mieux qu'un identifiant de l'Active Directory est inscrit dans VinaFoodService — pas son mot de passe ni ses droits. Il n'est pas
   égalisé : un délai artificiel coûterait un fil par tentative et rendrait la connexion plus lente à tous. Il est borné par le débit
   par origine et par (origine, identifiant), le délai progressif par compte et la règle du pare-feu applicatif.

## Options écartées
- **Quota global sans compteur de compte** : un attaquant dont la session est volée garderait 10 essais par quart d'heure sans fin.
- **Valeur par défaut des mandataires vide** : casserait la pile conteneurisée et le poste de développement ; le garde-fou par profil
  garde ces usages et refuse la production.
- **Égaliser le temps de réponse** par une attente : voir la décision 5.

## Conséquences
- (+) Une session ouverte ne permet plus d'éprouver le mot de passe sans limite ; l'échec de ressaisie pèse comme un échec de connexion.
- (+) Une configuration d'exploitation incomplète (mandataires, réseau de la plateforme) empêche le démarrage au lieu d'affaiblir la
  sécurité en silence.
- (−) Une personne qui se trompe plusieurs fois en ressaisissant son mot de passe subit le délai progressif à sa prochaine connexion.
- (−) L'écart de temps entre compte inconnu et compte inscrit demeure, nommé ici et borné par les débits.
