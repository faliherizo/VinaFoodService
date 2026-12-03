import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useAttribuer, useRetirerAttribution } from "../../application/cas-utilisation/useCommandesAcces";
import { useAttributions, useInstallationsPortee, useRoles } from "../../application/cas-utilisation/useLecturesAcces";
import type { Utilisateur } from "../../domaine/modele/Acces";
import { ListeAttributions } from "../composant/ListeAttributions";

interface Proprietes {
  readonly utilisateur: Utilisateur;
  readonly onFermer: () => void;
}

/** Rôles attribués à un utilisateur, attribution (tout le tenant ou une installation) et révocation (MT-07, CA-2, CA-4). */
export function ModaleAttributions({ utilisateur, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const attributions = useAttributions(utilisateur.id);
  const installations = useInstallationsPortee().data ?? [];
  const roles = useRoles().data ?? [];
  const attribution = useAttribuer(utilisateur.id);
  const retrait = useRetirerAttribution(utilisateur.id);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    attribution.mutate({ roleId: valeurDuChamp(donnees, "roleId"), installationId: valeurDuChamp(donnees, "installationId") });
  };
  return (
    <ModaleDialogue titre={t("identite.attributions.titre", { nom: utilisateur.nomAffiche })} onFermer={onFermer}>
      {attributions.isError && <AlerteErreur erreur={attributions.error} />}
      {retrait.isError && <AlerteErreur erreur={retrait.error} />}
      {attributions.data !== undefined && (
        <ListeAttributions attributions={attributions.data} installations={installations} onRetirer={(id) => retrait.mutate(id)} />
      )}
      <form onSubmit={soumettre} noValidate>
        {attribution.isError && <AlerteErreur erreur={attribution.error} />}
        <ChampSelection libelle={t("identite.attributions.role")} nom="roleId" optionVide={t("identite.attributions.choisirRole")}
          options={roles.map((role) => ({ valeur: role.id, libelle: `${role.code} — ${role.nom}` }))} erreur={attribution.error} />
        <ChampSelection libelle={t("identite.attributions.portee")} nom="installationId"
          optionVide={t("identite.attributions.toutLeTenant")}
          options={installations.map((installation) => ({ valeur: installation.id, libelle: `${installation.code} — ${installation.nom}` }))}
          erreur={attribution.error} />
        <button type="submit" disabled={attribution.isPending}>{t("identite.attributions.attribuer")}</button>
      </form>
    </ModaleDialogue>
  );
}
