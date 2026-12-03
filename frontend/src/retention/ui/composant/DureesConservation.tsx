import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useDefinirDurees } from "../../application/cas-utilisation/useRetention";
import { dureesSaisies, type CategorieRetention, type DureesRetention } from "../../domaine/modele/Retention";
import { ChampDuree } from "./ChampDuree";

interface Proprietes {
  readonly fixees: DureesRetention;
}

/** Durée active puis durée d'archivage d'une catégorie, sous le nom de sa famille. */
function DureesCategorie({ categorie, fixees, erreur }: { readonly categorie: CategorieRetention; readonly fixees: DureesRetention;
  readonly erreur: unknown }) {
  const { t } = useTranslation();
  return (
    <fieldset>
      <legend>{t("retention.categorieDeFamille", { categorie: t(`retention.categorie.${categorie.nom}`),
        famille: t(`retention.famille.${categorie.famille}`) })}</legend>
      {categorie.estProtegee && <p>{t("retention.protegee")}</p>}
      <ChampDuree nom={`durees.${categorie.nom}`} libelle={t("retention.dureeActive")} jours={fixees.durees[categorie.nom]} erreur={erreur}
        aide={t("retention.aide", { minimum: categorie.minimum, maximum: categorie.maximum })} />
      <ChampDuree nom={`archivages.${categorie.nom}`} libelle={t("retention.dureeArchivage")} jours={fixees.archivages[categorie.nom]}
        erreur={erreur} aide={t("retention.aideArchivage", { minimum: fixees.archivageMinimum, maximum: fixees.archivageMaximum })} />
    </fieldset>
  );
}

/** Durées de conservation par catégorie (MT-08 b, règle 1 ; MT-08 c, règle 2), enregistrées ensemble ; un champ vide retire la durée. */
export function DureesConservation({ fixees }: Proprietes) {
  const { t } = useTranslation();
  const definir = useDefinirDurees();
  const saisies = (formulaire: FormData, prefixe: string) => dureesSaisies(Object.fromEntries(fixees.categories
    .map((categorie) => [categorie.nom, valeurDuChamp(formulaire, `${prefixe}.${categorie.nom}`)])));
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    definir.mutate({ durees: saisies(formulaire, "durees"), archivages: saisies(formulaire, "archivages") });
  };
  return (
    <section aria-labelledby="titre-durees">
      <h2 id="titre-durees">{t("retention.durees")}</h2>
      <p>{t("retention.sansDuree")}</p>
      {definir.isError && <AlerteErreur erreur={definir.error} />}
      <form aria-labelledby="titre-durees" onSubmit={enregistrer} noValidate>
        {fixees.categories.map((categorie) => (
          <DureesCategorie key={categorie.nom} categorie={categorie} fixees={fixees} erreur={definir.error} />
        ))}
        <button type="submit" className="principal" disabled={definir.isPending}>{t("retention.enregistrer")}</button>
      </form>
      {definir.isSuccess && <p role="status">{t("retention.enregistrees")}</p>}
    </section>
  );
}
