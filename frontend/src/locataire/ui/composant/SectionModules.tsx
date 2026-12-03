import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import type { ModuleLocataire } from "../../domaine/modele/Locataire";

interface Proprietes {
  readonly modules: readonly ModuleLocataire[] | undefined;
  readonly erreur: unknown;
  readonly onModifier: () => void;
}

/** Modules du tenant (MT-10 a, CA-1, UI-54) : état de chacun, socle signalé ; la modification passe par une modale. */
export function SectionModules({ modules, erreur, onModifier }: Proprietes) {
  const { t } = useTranslation();
  return (
    <section aria-labelledby="titre-modules">
      <h2 id="titre-modules">{t("plateforme.modules.titre")}</h2>
      <p>{t("plateforme.modules.explication")}</p>
      {erreur !== null && <AlerteErreur erreur={erreur} />}
      {modules !== undefined && (
        <>
          <table>
            <caption>{t("plateforme.modules.tableau")}</caption>
            <thead>
              <tr>
                <th scope="col">{t("plateforme.modules.module")}</th>
                <th scope="col">{t("plateforme.modules.etat")}</th>
                <th scope="col">{t("plateforme.modules.requiert")}</th>
              </tr>
            </thead>
            <tbody>
              {modules.map((module) => (
                <tr key={module.code}>
                  <td>{t(`plateforme.module.${module.code}`, { defaultValue: module.code })}</td>
                  <td>{t(module.estSocle ? "plateforme.modules.socle" : module.estActif ? "plateforme.modules.actif" : "plateforme.modules.inactif")}</td>
                  <td>{module.dependances.length === 0 ? "—" : module.dependances.map((code) => t(`plateforme.module.${code}`, { defaultValue: code })).join(", ")}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <button type="button" onClick={onModifier}>{t("plateforme.modules.modifier")}</button>
        </>
      )}
    </section>
  );
}
