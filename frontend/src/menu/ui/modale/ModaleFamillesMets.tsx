import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useClasserMets } from "../../application/cas-utilisation/useRegles";
import type { MetsClasse, ReferencesMenu } from "../../domaine/modele/Composition";
import { CasesReferences } from "../composant/CasesReferences";

interface Proprietes {
  readonly mets: MetsClasse;
  readonly references: ReferencesMenu;
  readonly onFermer: () => void;
}

/** Familles d'aliments d'un mets (0 à 5, en vigueur), sur la version lue de son classement ; tout le tenant (`menu.configurer`). */
export function ModaleFamillesMets({ mets, references, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const classement = useClasserMets();
  const erreur = classement.error;
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const familles = new FormData(evenement.currentTarget).getAll("familles").filter((valeur) => typeof valeur === "string");
    classement.mutate({ recetteId: mets.id, familles, version: mets.version }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("menu.familles.titreModale", { nom: mets.nom })} onFermer={onFermer}>
      <form onSubmit={enregistrer} noValidate>
        <CasesReferences legende={t("menu.familles.legende")} aide={t("menu.familles.aide")} nom="familles"
          references={references.familles} choisies={mets.familles} erreur={erreur} />
        {erreur instanceof ErreurApi && erreur.conflit !== null && (
          <AlerteConflitVersion conflit={erreur.conflit} enRechargement={false} onRecharger={onFermer} />
        )}
        {erreur !== null && !(erreur instanceof ErreurApi && (erreur.conflit !== null || erreur.erreurDuChamp("familles") !== undefined)) && (
          <AlerteErreur erreur={erreur} />
        )}
        <div className="actions">
          <button type="submit" disabled={classement.isPending}>{t("menu.familles.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
