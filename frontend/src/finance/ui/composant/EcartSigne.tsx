/** Écart signé : la forme vue est masquée aux lecteurs d'écran, qui lisent « plus » ou « moins » en toutes lettres. */
export function EcartSigne({ ecriture }: { readonly ecriture: { readonly vu: string; readonly lu: string } }) {
  return (
    <>
      <span aria-hidden="true">{ecriture.vu}</span>
      <span className="visuellement-masque">{ecriture.lu}</span>
    </>
  );
}
