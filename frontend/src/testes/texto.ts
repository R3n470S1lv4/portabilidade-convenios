/** Texto do elemento, com espaço comum no lugar do não separável que o `Intl` põe entre "R$" e o valor. */
export function obterTexto(elemento: Element | null): string {
  return (elemento?.textContent ?? '').replace(/\u00a0/g, ' ');
}
