import { MutationObserver, onlineManager, QueryObserver } from '@tanstack/react-query';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { criarQueryClient } from './consultas';

const falhar = () => vi.fn(() => Promise.reject(new Error('falhou')));

describe('TanStack Query', () => {
  afterEach(() => onlineManager.setOnline(true));

  // Sem rede, o padrão da biblioteca é pausar e reenviar sozinha quando a rede volta.
  it.each([true, false])('não repete nem adia o envio (rede: %s)', async (comRede) => {
    onlineManager.setOnline(comRede);
    const mutationFn = falhar();

    await expect(new MutationObserver(criarQueryClient(), { mutationFn }).mutate()).rejects.toThrow('falhou');

    expect(mutationFn).toHaveBeenCalledOnce();
  });

  it.each([true, false])('não repete nem adia a consulta (rede: %s)', async (comRede) => {
    onlineManager.setOnline(comRede);
    const queryFn = falhar();

    const consulta = new QueryObserver(criarQueryClient(), { queryKey: ['x'], queryFn });
    expect((await consulta.refetch()).isError).toBe(true);

    expect(queryFn).toHaveBeenCalledOnce();
  });
});
