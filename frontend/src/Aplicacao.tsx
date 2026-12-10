import { QueryClientProvider } from '@tanstack/react-query';
import { type ComponentProps, useState } from 'react';
import { RouterProvider } from 'react-router';
import { criarQueryClient } from './consultas';

type Props = { readonly roteador: ComponentProps<typeof RouterProvider>['router'] };

export function Aplicacao({ roteador }: Props) {
  const [queryClient] = useState(criarQueryClient);
  return (
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={roteador} />
    </QueryClientProvider>
  );
}
