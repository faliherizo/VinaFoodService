# Bac à sable Entra ID (MT-12)

Simulateur **local** des points d'accès v2.0 d'Entra ID, sans dépendance. Comptes et répertoires fictifs, sans mot de passe : le compte
se choisit. Ce n'est pas un service de Microsoft ; refuse de démarrer avec `NODE_ENV=production`.

```bash
npm test                                             # essais du simulateur
docker compose --profile entra up -d entra-bac-a-sable   # http://localhost:8126
```

## Reproduit (documentation Microsoft consultée le 25 novembre 2026)
| Comportement | Page |
|---|---|
| Chemins v2.0, émetteur par répertoire terminé par `/v2.0` | [v2-protocols-oidc](https://learn.microsoft.com/en-us/entra/identity-platform/v2-protocols-oidc), [access-tokens](https://learn.microsoft.com/en-us/entra/identity-platform/access-tokens) |
| `aud` = identifiant client de l'API en v2 ; `oid`, `tid`, `azp`, `azpacr`, `scp`, `uti`, `ver` ; `sub` propre à l'application | [access-token-claims-reference](https://learn.microsoft.com/en-us/entra/identity-platform/access-token-claims-reference) |
| Jeton d'accès Graph non vérifiable sans étendue d'API | [access-tokens](https://learn.microsoft.com/en-us/entra/identity-platform/access-tokens) |
| PKCE S256, redirection `spa` et CORS, code d'environ 1 minute, renouvellement de 24 h | [v2-oauth2-auth-code-flow](https://learn.microsoft.com/en-us/entra/identity-platform/v2-oauth2-auth-code-flow) |
| RS256, `kid`, plusieurs clés, durée 60 à 90 minutes | [access-tokens](https://learn.microsoft.com/en-us/entra/identity-platform/access-tokens), [signing-key-rollover](https://learn.microsoft.com/en-us/entra/identity-platform/signing-key-rollover) |
| Dépassement de 200 groupes (`_claim_names`) | [id-token-claims-reference](https://learn.microsoft.com/en-us/entra/identity-platform/id-token-claims-reference) |
| Erreurs AADSTS 50011, 50034, 50058, 50105, 50147, 50148, 50149 | [reference-error-codes](https://learn.microsoft.com/en-us/entra/identity-platform/reference-error-codes) |

## Non reproduit ou non vérifié
- Accès conditionnel, multifacteur, consentement, invités B2B, jetons v1, évaluation continue, session unique, déconnexion frontale.
- Codes 70003, 70008, 90002, 700016 et 700084 : plausibles, **non vérifiés** dans la page officielle ; le code client ne doit pas s'y fier.
- Précision du format des identifiants opaques. Une recette dans un vrai répertoire reste **nécessaire** avant la production.

## Commandes d'essai (absentes d'Entra ID)
`POST /_essai/cles` (`panne=true|false`), `/_essai/rotation` (`tid`), `/_essai/jeton` (`tid`, `oid`, `revendications` JSON, `null` retire).
