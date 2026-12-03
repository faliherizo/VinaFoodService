import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import type { ModuleLocataire } from "../../domaine/modele/Locataire";
import { modulesInactifs } from "../../domaine/regle/modulesInactifs";

interface Proprietes {
  readonly modules: readonly ModuleLocataire[];
  readonly erreur: unknown;
  readonly enCours: boolean;
  readonly onEnregistrer: (inactifs: readonly string[]) => void;
  readonly onFermer: () => void;
}

/**
 * Modules actifs du tenant (MT-10 a) : une case par module, cochée s'il est actif ; ceux du socle restent cochés et désactivés.
 * Le serveur refuse sur le champ « inactifs » un module du socle, inconnu ou encore requis par un module actif.
 */
export function ModaleModules({ modules, erreur, enCours, onEnregistrer, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("inactifs") : undefined;
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const coches = new FormData(evenement.currentTarget).getAll("actifs").filter((valeur) => typeof valeur === "string");
    onEnregistrer(modulesInactifs(modules, coches));
  };
  return (
    <ModaleDialogue titre={t("plateforme.modules.modifier")} onFermer={onFermer}>
      <form onSubmit={enregistrer} noValidate>
        <fieldset className="champ-formulaire" aria-describedby={code === undefined ? undefined : "erreur-modules"}>
          <legend>{t("plateforme.modules.actifs")}</legend>
          {modules.map((module) => (
            <label key={module.code} className="case">
              <input type="checkbox" name="actifs" value={module.code} defaultChecked={module.estActif || module.estSocle}
                disabled={module.estSocle} />
              {` ${t(`plateforme.module.${module.code}`, { defaultValue: module.code })}`}
              {module.estSocle && ` (${t("plateforme.modules.socle")})`}
            </label>
          ))}
          {code !== undefined && <p id="erreur-modules" className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
        </fieldset>
        {erreur !== null && <AlerteErreur erreur={erreur} />}
        <div className="actions">
          <button type="submit" className="principal" disabled={enCours}>{t("plateforme.modules.enregistrer")}</button>
          <button type="button" onClick={onFermer}>{t("commun.annuler")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
