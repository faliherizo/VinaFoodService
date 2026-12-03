import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDetacherIdentite, useInviter, useRattacherIdentite } from "../../application/cas-utilisation/useCommandesAcces";
import { useIdentitesExternes } from "../../application/cas-utilisation/useLecturesAcces";
import type { Utilisateur } from "../../domaine/modele/Acces";

interface Proprietes {
  readonly utilisateur: Utilisateur;
  readonly onFermer: () => void;
}

/** Identités rattachées et leur détachement. */
function ListeIdentites({ utilisateur }: { readonly utilisateur: string }) {
  const { t } = useTranslation();
  const identites = useIdentitesExternes(utilisateur);
  const detachement = useDetacherIdentite(utilisateur);
  return (
    <>
      {identites.isError && <AlerteErreur erreur={identites.error} />}
      {detachement.isError && <AlerteErreur erreur={detachement.error} />}
      {identites.data?.length === 0 && <p>{t("identite.identites.aucune")}</p>}
      {identites.data !== undefined && identites.data.length > 0 && (
        <ul aria-label={t("identite.identites.liste")}>
          {identites.data.map((identite) => (
            <li key={identite.id}>
              <span>{identite.sujetExterne}</span>{" "}
              <button type="button" disabled={detachement.isPending} onClick={() => { detachement.mutate(identite.id); }}>
                {t("identite.identites.detacher", { sujet: identite.sujetExterne })}
              </button>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}

/** Invitation à usage unique : le code n'est affiché qu'une fois. */
function SectionInvitation({ utilisateur }: { readonly utilisateur: string }) {
  const { t, i18n } = useTranslation();
  const invitation = useInviter(utilisateur);
  return (
    <section aria-labelledby="titre-invitation">
      <h3 id="titre-invitation">{t("identite.identites.invitation")}</h3>
      <p>{t("identite.identites.aideInvitation")}</p>
      {invitation.isError && <AlerteErreur erreur={invitation.error} />}
      {invitation.data !== undefined && (
        <p role="status">
          {t("identite.identites.codeEmis", { code: invitation.data.code,
            expiration: new Date(invitation.data.expireLe).toLocaleString(i18n.language) })}
        </p>
      )}
      <button type="button" disabled={invitation.isPending} onClick={() => { invitation.mutate(); }}>{t("identite.identites.inviter")}</button>
    </section>
  );
}

/**
 * Identités du fournisseur de l'organisation rattachées à un compte (MT-12 a, CA-8, UI-73) : rattachement par l'identifiant immuable
 * (Entra ID : « oid »), détachement, invitation à usage unique. Jamais d'après le courriel.
 */
export function ModaleIdentites({ utilisateur, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const rattachement = useRattacherIdentite(utilisateur.id);
  const rattacher = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = evenement.currentTarget;
    rattachement.mutate(valeurDuChamp(new FormData(formulaire), "sujetExterne").trim(), { onSuccess: () => { formulaire.reset(); } });
  };
  return (
    <ModaleDialogue titre={t("identite.identites.titre", { nom: utilisateur.nomAffiche })} onFermer={onFermer}>
      <p>{t("identite.identites.explication")}</p>
      <ListeIdentites utilisateur={utilisateur.id} />
      <form onSubmit={rattacher} noValidate>
        {rattachement.isError && <AlerteErreur erreur={rattachement.error} />}
        <ChampFormulaire libelle={t("identite.identites.sujetExterne")} nom="sujetExterne" erreur={rattachement.error}
          aide={t("identite.identites.aideSujet")} />
        <button type="submit" disabled={rattachement.isPending}>{t("identite.identites.rattacher")}</button>
      </form>
      <SectionInvitation utilisateur={utilisateur.id} />
    </ModaleDialogue>
  );
}
