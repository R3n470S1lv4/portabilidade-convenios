import { type ReactNode, useEffect, useRef } from 'react';

type Props = {
  readonly enviando: boolean;
  /** Impede o envio por outro motivo, sem mexer no foco ao terminar. */
  readonly bloqueado?: boolean;
  readonly children: ReactNode;
};

/** Desabilitado durante o envio. Ao terminar, recupera o foco, que o navegador tira do botão desabilitado. */
export function BotaoDeEnvio({ enviando, bloqueado = false, children }: Props) {
  const botao = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    if (!enviando) {
      return undefined;
    }
    return () => {
      // Se o usuário foi para outro lugar, o foco fica lá.
      if (document.activeElement === document.body) {
        botao.current?.focus();
      }
    };
  }, [enviando]);

  return <button ref={botao} type="submit" disabled={enviando || bloqueado}>{children}</button>;
}
