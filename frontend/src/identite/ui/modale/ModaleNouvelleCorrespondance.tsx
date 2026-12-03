import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useAjouterCorrespondance } from "../../application/cas-utilisation/useAnnuaire";
import { useRoles } from "../../application/cas-utilisation/useLecturesAcces";

interface Proprietes {
  readonly onFermer: () => void;
}

/** Ajout d'une correspondance groupe de l'AD (DN) → rôle du tenant (VM-06, CA-5) ; un doublon est refusé (409). */
export function ModaleNouvelleCorrespondance({ onFermer }: Proprietes) {
  const { t } = useTranslation();
  const roles = useRoles();
  const ajout = useAjouterCorrespondance();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    ajout.mutate({ groupe: valeurDuChamp(donnees, "groupe").trim(), roleId: valeurDuChamp(donnees, "roleId") }, { onSuccess: onFermer });
  };
  const options = (roles.data ?? []).map((role) => ({ valeur: role.id, libelle: `${role.code} — ${role.nom}` }));
  return (
    <ModaleDialogue titre={t("annuaire.groupes.creation.titre")} onFermer={onFermer}>
      {ajout.isError && <AlerteErreur erreur={ajout.error} />}
      {roles.isError && <AlerteErreur erreur={roles.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("annuaire.groupes.colonne.groupe")} nom="groupe" erreur={ajout.error}
          aide={t("annuaire.groupes.creation.aideGroupe")} />
        <ChampSelection libelle={t("annuaire.groupes.colonne.role")} nom="roleId" options={options} erreur={ajout.error}
          optionVide={t("annuaire.groupes.creation.choisirRole")} />
        <button type="submit" disabled={ajout.isPending}>{t("annuaire.groupes.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
