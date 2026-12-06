import { useId } from "react";
import type { IndicateurTableau, ProfilTableau } from "../../domaine/modele/TableauDeBord";
import { ecartRelatif, periodiciteDuProfil } from "../../domaine/regle/tableauDeBord";
import type { FormatsTableau } from "./useFormatsTableau";

interface Proprietes {
  readonly indicateur: IndicateurTableau;
  readonly profil: ProfilTableau;
  readonly formats: FormatsTableau;
}

/** Valeur écrite : « Indisponible », « Aucune mesure » (rien à mesurer), ou la valeur, précédée de « au moins » si partielle. */
function texteValeur({ indicateur, formats }: Omit<Proprietes, "profil">): string {
  const { t } = formats.rapport;
  if (!indicateur.disponible) return t("pilotage.tableauDeBord.indisponible");
  if (indicateur.valeur === null) return t("pilotage.tableauDeBord.aucuneMesure");
  const valeur = formats.valeur(indicateur, indicateur.valeur);
  return indicateur.partiel ? t("pilotage.tableauDeBord.auMoins", { valeur }) : valeur;
}

/** Comparaison à la période précédente : « novembre 2026 : 8,00 $ (+50 %) ». */
function Comparaison({ indicateur, profil, formats }: Proprietes) {
  if (indicateur.periodeComparee === null || indicateur.valeurComparee === null || !indicateur.disponible) return null;
  const ecart = ecartRelatif(indicateur);
  const periode = formats.rapport.periode(periodiciteDuProfil(profil), indicateur.periodeComparee);
  const valeur = formats.valeur(indicateur, indicateur.valeurComparee);
  return (
    <span className="indicateur-precision">
      {ecart === null ? formats.rapport.t("pilotage.tableauDeBord.compareeSansEcart", { periode, valeur })
        : formats.rapport.t("pilotage.tableauDeBord.comparee", { periode, valeur, ecart: formats.rapport.pourcentageSigne(ecart) })}
    </span>
  );
}

/** Définition de l'indicateur et facteurs publiés qui expliquent sa valeur (ADR 0104), repliés par défaut. */
function Definition({ indicateur, formats, titre }: Omit<Proprietes, "profil"> & { readonly titre: string }) {
  const { t } = formats.rapport;
  return (
    <details className="indicateur-definition">
      <summary>{t("pilotage.tableauDeBord.definition")}<span className="visuellement-masque"> {titre}</span></summary>
      <p>{t(`pilotage.tableauDeBord.indicateur.${indicateur.code}.definition`)}</p>
      {indicateur.facteurs.length > 0 && (
        <dl className="facteurs-indicateur">
          {indicateur.facteurs.map((facteur) => (
            <div key={facteur.code}>
              <dt>{t(`pilotage.tableauDeBord.facteur.${facteur.code}`)}</dt>
              <dd>{facteur.code === "MONTANT" ? formats.rapport.montant(facteur.valeur) : formats.rapport.nombre(facteur.valeur)}</dd>
            </div>
          ))}
        </dl>
      )}
    </details>
  );
}

/**
 * Carte d'un indicateur (maquette 01) : titre, valeur et unité, période, sites comptés, comparaison ; son nom accessible les réunit.
 * Rien ne dépend de la couleur ; une valeur partielle s'écrit « au moins » ; une lecture échouée est annoncée (région vivante).
 */
export function CarteIndicateur({ indicateur, profil, formats }: Proprietes) {
  const { t } = formats.rapport;
  const id = useId();
  const titre = t(`pilotage.tableauDeBord.indicateur.${indicateur.code}.titre`);
  return (
    <li className={indicateur.disponible ? "indicateur" : "indicateur indicateur-indisponible"}
      aria-labelledby={`${id}-titre ${id}-valeur ${id}-periode`}>
      <span className="indicateur-libelle" id={`${id}-titre`}>{titre}</span>
      <strong className="indicateur-valeur" id={`${id}-valeur`}>{texteValeur({ indicateur, formats })}</strong>
      <span className="indicateur-precision" id={`${id}-periode`}>
        {t("pilotage.tableauDeBord.portee", { horizon: formats.horizon(indicateur, profil), count: indicateur.nombreSites })}
      </span>
      <Comparaison indicateur={indicateur} profil={profil} formats={formats} />
      {indicateur.partiel && indicateur.disponible && <span className="indicateur-precision">{t("pilotage.tableauDeBord.partiel")}</span>}
      <p role="status" className="indicateur-motif">
        {indicateur.disponible ? "" : t(`commun.erreur.${indicateur.motif ?? "pilotage.indicateur.indisponible"}`,
          { defaultValue: t("commun.erreur.pilotage.indicateur.indisponible") })}
      </p>
      {indicateur.disponible && <Definition indicateur={indicateur} formats={formats} titre={titre} />}
    </li>
  );
}
