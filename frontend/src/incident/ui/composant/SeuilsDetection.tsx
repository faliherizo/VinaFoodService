import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useRemplacerSeuils } from "../../application/cas-utilisation/useIncident";
import type { RegleDetection, Seuils } from "../../domaine/modele/Incident";

/** Nombre saisi ; une saisie vide ou non entière devient 0, refusé par le serveur sur son champ. */
const entier = (texte: string) => (Number.isInteger(Number(texte)) && texte.trim() !== "" ? Number(texte) : 0);

type Genre = "echecsAuthentification" | "exports";

const GENRES: readonly Genre[] = ["echecsAuthentification", "exports"];

const regleSaisie = (donnees: FormData, genre: Genre): RegleDetection => ({ seuil: entier(valeurDuChamp(donnees, `${genre}.seuil`)),
  fenetreMinutes: entier(valeurDuChamp(donnees, `${genre}.fenetreMinutes`)) });

/**
 * Règles de détection d'accès anormal (ADR 0196) : échecs d'authentification d'un compte et exports d'une personne, observés au journal
 * des accès ; celles du tenant, ou à défaut celles de la plateforme. Remplacées sur la version lue (ADR 0040).
 */
export function SeuilsDetection({ seuils }: { readonly seuils: Seuils }) {
  const { t, i18n } = useTranslation();
  const remplacer = useRemplacerSeuils();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    remplacer.mutate({ regles: { echecsAuthentification: regleSaisie(donnees, "echecsAuthentification"),
      exports: regleSaisie(donnees, "exports") }, version: seuils.version });
  };
  const { bornes } = seuils;
  return (
    <section aria-labelledby="titre-seuils">
      <h2 id="titre-seuils">{t("incident.seuils.titre")}</h2>
      <p>{t(seuils.estParDefaut ? "incident.seuils.plateforme" : "incident.seuils.propres")}</p>
      {remplacer.isError && <AlerteErreur erreur={remplacer.error} />}
      <form aria-labelledby="titre-seuils" onSubmit={enregistrer} noValidate>
        {GENRES.map((genre) => (
          <fieldset key={genre}>
            <legend>{t(`incident.seuils.${genre}.titre`)}</legend>
            <ChampFormulaire libelle={t(`incident.seuils.${genre}.seuil`)} nom={`${genre}.seuil`} erreur={remplacer.error}
              valeurInitiale={String(seuils[genre].seuil)} aide={t(`incident.seuils.${genre}.aideSeuil`, { maximum: formaterNombre(bornes.seuilMaximum, i18n.language) })} />
            <ChampFormulaire libelle={t(`incident.seuils.${genre}.fenetre`)} nom={`${genre}.fenetreMinutes`} erreur={remplacer.error}
              valeurInitiale={String(seuils[genre].fenetreMinutes)}
              aide={t("incident.seuils.aideFenetre", { minimum: formaterNombre(bornes.fenetreMinimaleMinutes, i18n.language),
                maximum: formaterNombre(bornes.fenetreMaximaleMinutes, i18n.language) })} />
          </fieldset>
        ))}
        <button type="submit" className="principal" disabled={remplacer.isPending}>{t("incident.seuils.enregistrer")}</button>
      </form>
      {remplacer.isSuccess && <p role="status">{t("incident.seuils.enregistres")}</p>}
    </section>
  );
}
