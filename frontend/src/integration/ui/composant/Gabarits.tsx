import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useTelechargerGabarit } from "../../application/cas-utilisation/useReprise";
import type { TypeReprise } from "../../domaine/modele/Reprise";

/** Gabarit téléchargeable de chaque type publié, dans la langue de l'interface (en-tête fr-CA ou en-CA). */
export function Gabarits({ types }: { readonly types: readonly TypeReprise[] }) {
  const { t, i18n } = useTranslation();
  const telechargement = useTelechargerGabarit();
  const enregistrer = useEnregistrerFichier();
  const anglais = i18n.language.startsWith("en");
  return (
    <section aria-labelledby="titre-gabarits">
      <h2 id="titre-gabarits">{t("integration.reprise.gabarits.titre")}</h2>
      {telechargement.isError && <AlerteErreur erreur={telechargement.error} />}
      <ul className="liste-gabarits">
        {types.map((type) => {
          const libelle = t(`integration.reprise.types.${type.type}`, { defaultValue: type.type });
          const colonnes = type.colonnes.map((colonne) => (anglais ? colonne.nomEn : colonne.nomFr)).join(", ");
          return (
            <li key={type.type}>
              <span>{t("integration.reprise.gabarits.colonnes", { type: libelle, colonnes })}</span>
              <button type="button" disabled={telechargement.isPending}
                onClick={() => telechargement.mutate(type.type, { onSuccess: enregistrer })}>
                {t("integration.reprise.gabarits.telecharger", { type: libelle })}
              </button>
            </li>
          );
        })}
      </ul>
    </section>
  );
}
