import { QueryClient } from '@tanstack/react-query';

/**
 * Nada se repete sozinho: quem decide tentar de novo é o usuário. `networkMode: 'always'` impede que, sem
 * rede, a biblioteca guarde o envio para mais tarde em vez de falhar.
 */
export function criarQueryClient(): QueryClient {
  return new QueryClient({
    defaultOptions: {
      queries: {
        retry: false,
        networkMode: 'always',
        refetchOnWindowFocus: false,
        refetchOnReconnect: false,
      },
      mutations: { retry: false, networkMode: 'always' },
    },
  });
}
