type Props = { readonly dados: readonly (readonly [termo: string, valor: string])[] };

export function ListaDeDados({ dados }: Props) {
  return (
    <dl className="dados">
      {dados.map(([termo, valor]) => (
        <div key={termo}>
          <dt>{termo}</dt>
          <dd>{valor}</dd>
        </div>
      ))}
    </dl>
  );
}
