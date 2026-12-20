# Se connecter à l'application en local

En local, on se connecte par la page **Connexion**, en choisissant un **utilisateur de démonstration**
([ADR 0018](adr/0018-connexion-de-demonstration-en-profil-local.md)). Deux autres voies existent : le royaume Keycloak fédéré à
l'annuaire de démonstration ([ADR 0026](adr/0026-authentification-par-annuaire-ldap.md)) et le fournisseur
d'identité que l'éditeur inscrit pour chaque organisation ([ADR 0036](adr/0036-fournisseur-identite-par-tenant.md)), essayé en local avec
le [bac à sable Entra ID](../docker/entra-bac-a-sable/README.md) (section ci-dessous). Toutes les données sont fictives.

## Démarrer et ouvrir l'application

| Mode | Commande | Adresse |
|---|---|---|
| Pile conteneurisée (recommandé) | `docker compose up -d --build` | <http://localhost:5196> |
| Développement (Vite + API locale) | `docker compose up -d postgres`, puis `cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local`, puis `cd frontend && npm run dev` | <http://localhost:5191> |

Toute page ouverte sans session mène à `/connexion`. Après le choix d'un profil, l'application revient à la page demandée.

## Utilisateurs de démonstration

| Bouton sur la page Connexion | Sujet | Organisation | Ce qu'il peut faire |
|---|---|---|---|
| Administratrice — Organisation de démonstration (tous les droits) | `developpeur-local` | Organisation de démonstration (`0f3c2b1a-…-00000000d3a0`) | Tous les écrans du tenant : usagers, parcours, résultats, intégration, administration, configuration |
| Administratrice — Organisation voisine (vérifier l'isolation) | `developpeur-local` | Organisation voisine (`0f3c2b1a-…-00000000e2e9`) | Les mêmes droits, dans un autre tenant : rien de l'organisation de démonstration n'y est visible |
| Opérateur de la plateforme — console des tenants | `operateur-plateforme` | aucune (portée plateforme) | Console des tenants : inscrire, suspendre, demander une destruction, activer les modules ; offres et abonnements ; taxes, tarifs et préfactures ; lire les métriques par tenant |
| Approbatrice de la plateforme — seconde validation d'une destruction | `approbatrice-plateforme` | aucune (portée plateforme) | Approuver une destruction demandée par l'opérateur (double validation) |

Les droits d'un utilisateur de tenant viennent de **ses rôles dans l'organisation** (écran *Administration › Utilisateurs et rôles*),
pas du jeton : pour essayer un profil restreint, créez un rôle et attribuez-le dans cet écran.

## Session

- **Durée : 8 h.** À l'expiration, ou si l'API refuse la session (par exemple après la réinitialisation de la base), l'application
  revient à la Connexion avec le message « Votre session a expiré » : choisissez à nouveau un profil.
- **Se déconnecter** (bouton du bandeau) ferme la session ; un rechargement ne la rouvre pas.
- La session est propre à l'**onglet** : deux onglets peuvent être connectés avec deux utilisateurs différents (pratique pour la
  double validation).

## Ajouter ou modifier un profil

Les profils sont des données de configuration du profil `local`, dans
[`backend/src/main/resources/application-local.yml`](../backend/src/main/resources/application-local.yml), sous
`vinafood.developpement.connexion.profils` : code, libellés `fr-CA` / `en-CA`, sujet, et soit `locataire` (tenant), soit
`permissions-plateforme` (console). Un nouveau sujet de tenant doit exister dans l'organisation (données `identite/demo.sql` ou
écran *Utilisateurs et rôles*). Redémarrez l'API pour appliquer le changement.

## Jetons en ligne de commande (API, outils)

```bash
cd backend
outils/jeton-dev.sh                                    # administratrice de l'organisation de démonstration
SUJET=autre-utilisateur outils/jeton-dev.sh           # autre sujet du tenant (ses droits viennent de ses rôles)
outils/jeton-dev.sh --plateforme                       # opérateur de la plateforme (tenants, offres, facturation)
curl -H "Authorization: Bearer $(outils/jeton-dev.sh)" http://localhost:8123/api/v1/installations
```

En mode Vite, `VITE_JETON_DEVELOPPEMENT=$(../backend/outils/jeton-dev.sh) npm run dev` ouvre directement une session (utilisé par
les tests de bout en bout locaux) ; sans cette variable, on passe par la page Connexion. Les specs e2e d'un visiteur sans session
(MT-02 ter, EFT-006) ferment d'abord la session de l'onglet (`visiteur` de `e2e/src/session.ts`) : elles passent par la page
Connexion avec ou sans jeton initial.

## Dépannage

| Symptôme | Cause | Que faire |
|---|---|---|
| « Votre session a expiré » | Session de plus de 8 h, ou base réinitialisée | Choisir à nouveau un profil |
| La Connexion dit de passer par le fournisseur d'identité de l'organisation | L'API ne tourne pas en profil `local` (`VINAFOOD_PROFILS`) | Démarrer l'API avec le profil `local` (par défaut dans `docker compose`) |
| Un écran répond « Vous n'avez pas la permission » | Le rôle de l'utilisateur ne porte pas cette permission | Ajouter la permission au rôle dans *Utilisateurs et rôles*, ou choisir l'administratrice |
| L'API ne démarre pas après un changement de migration | Changeset Liquibase modifié après son application à la base `vinafood` | `docker compose stop api`, réinitialiser la base de démonstration (`docker exec vinafood-postgres dropdb -U vinafood_proprietaire vinafood && docker exec vinafood-postgres createdb -U vinafood_proprietaire vinafood`), puis `docker compose up -d api web` |

> **Jamais hors du poste.** En profil `local`, quiconque atteint l'API peut ouvrir une session de démonstration : la pile locale ne
> doit pas être exposée sur un réseau. Hors des profils `local` et `test`, ces routes n'existent pas (refus par défaut).

## Connexion par le fournisseur d'une organisation (bac à sable Entra ID)

1. `docker compose --profile entra up -d entra-bac-a-sable` (simulateur sur <http://localhost:8126>).
2. Console de la plateforme (profil « Opérateur de la plateforme ») → fiche du tenant → **Définir le fournisseur d'identité** :
   émetteur `http://localhost:8126/11111111-aaaa-4aaa-8aaa-000000000001/v2.0`, clés
   `http://entra-bac-a-sable:8080/11111111-aaaa-4aaa-8aaa-000000000001/discovery/v2.0/keys`, client, audience et étendue du répertoire
   (fichier `docker/entra-bac-a-sable/repertoires.json`), revendication `oid`. Le réseau interne n'est admis qu'en profil local.
3. Accès et rôles du tenant → **Identités** d'un utilisateur → rattacher son `oid`, ou émettre une invitation.
4. Ouvrir `/connexion?organisation=<code du tenant>` et choisir le compte dans le simulateur.

Une personne authentifiée sans compte rattaché voit « Aucun compte dans l'application » et n'a accès à rien ; elle peut saisir un code
d'invitation. Le simulateur ne remplace pas une recette dans un vrai répertoire Entra ID.

## Connexion par compte local (VM-02, ADR 0039)

En profil `local`, le contexte Liquibase `demo` active la connexion locale du tenant fictif de démonstration (code `demo`) et ouvre
un compte local à l'utilisateur fictif `developpeur-local`. Son mot de passe **de démonstration**, public et sans valeur hors du
poste, est `Demo-VinaFoodService-2026!`. Sur `/connexion`, section « Compte local » : organisation `demo`, identifiant `developpeur-local`.

- Après les échecs tolérés, chaque échec impose un délai progressif (1 s, 2 s, 4 s…, au plus le délai maximal du tenant) : pour un
  essai de refus, utiliser un identifiant inexistant plutôt que ce compte.
- Le lien de réinitialisation part par courriel ; sans SMTP configuré (`spring.mail.host`), l'envoi échoue et l'API le consigne
  (« Lien de réinitialisation non envoyé : CANAL_NON_CONFIGURE »), sans adresse ni jeton.
