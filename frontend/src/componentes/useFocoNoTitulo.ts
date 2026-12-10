import { useEffect, useRef } from 'react';
import { useLocation, useNavigationType } from 'react-router';

/**
 * Ao navegar, leva o foco ao título da página, como faria uma carga comum. Sem isso, o leitor de tela não
 * avisa que a página mudou. A carga inicial e o redirecionamento de `/` não movem o foco.
 */
export function useFocoNoTitulo() {
  const { pathname } = useLocation();
  const tipo = useNavigationType();
  const anterior = useRef(pathname);

  useEffect(() => {
    if (anterior.current === pathname) {
      return;
    }
    anterior.current = pathname;
    if (tipo !== 'REPLACE') {
      document.querySelector<HTMLElement>('h1')?.focus();
    }
  }, [pathname, tipo]);
}
