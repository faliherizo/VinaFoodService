import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useLierRolesGroupe } from "../../application/cas-utilisation/useFederation";
import { useRoles } from "../../application/cas-utilisation/useLecturesAcces";
import type { GroupeProvisionne } from "../../domaine/modele/Federation";

interface Proprietes {
  readonly groupe: GroupeProvisionne;
  readonly onFermer: () => void;
}

/**
 * Rôles du tenant liés à un groupe provisionné (VF-26, CA-3, ENF-09) : la liste cochée remplace la précédente ; aucune case cochée
 * retire tout rôle au groupe. Les rôles des membres sont recalculés à l'enregistrement. Les refus (rôle inconnu, plus de 50 rôles,
 * groupe disparu) portent sur la liste entière : ils s'affichent dans l'alerte de la modale.
 */
export function ModaleRolesGroupe({ groupe, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const roles = useRoles();
  const liaison = useLierRolesGroupe();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const roleIds = new FormData(evenement.currentTarget).getAll("roleIds").filter((valeur): valeur is string => typeof valeur === "string");
    liaison.mutate({ groupe: groupe.id, roleIds }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("federation.groupes.liaison.titre", { groupe: groupe.nom })} onFermer={onFermer}>
      <p>{t("federation.groupes.liaison.explication")}</p>
      {liaison.isError && <AlerteErreur erreur={liaison.error} />}
      {roles.isError && <AlerteErreur erreur={roles.error} />}
      <form onSubmit={soumettre} noValidate>
        <fieldset>
          <legend>{t("federation.groupes.liaison.roles")}</legend>
          {(roles.data ?? []).map((role) => (
            <label key={role.id} className="case">
              <input type="checkbox" name="roleIds" value={role.id} defaultChecked={groupe.roleIds.includes(role.id)} />
              {` ${role.code} — ${role.nom}`}
            </label>
          ))}
        </fieldset>
        <button type="submit" disabled={liaison.isPending}>{t("federation.groupes.liaison.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
