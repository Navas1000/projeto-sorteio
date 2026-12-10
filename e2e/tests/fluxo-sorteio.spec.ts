import { test, expect } from '@playwright/test';
import { cadastrar, emailUnico, entrar } from './utils';

// E2E 1: o caminho completo de um usuário, do cadastro até o fim do sorteio.
test('usuário se cadastra, faz login e sorteia todos os números sem repetir', async ({ page }) => {
  const email = emailUnico();
  await cadastrar(page, email, 'segredo123');
  await entrar(page, email, 'segredo123');

  // Cria uma sessão de 1 a 5
  await page.locator('#min').fill('1');
  await page.locator('#max').fill('5');
  await page.getByRole('button', { name: 'Criar Sessão' }).click();
  await expect(page.getByRole('heading', { name: 'Sessão: 1 a 5' })).toBeVisible();

  // Sorteia 5 vezes: os 5 números do intervalo, sem repetição
  const sortear = page.getByRole('button', { name: /Sortear/ });
  for (let vez = 1; vez <= 5; vez++) {
    await sortear.click();
    await expect(page.getByText(`Sorteados: ${vez} / 5`)).toBeVisible();
  }
  const numeros = (await page.locator('.numero-item').allInnerTexts()).map(Number).sort();
  expect(numeros).toEqual([1, 2, 3, 4, 5]);

  // A sexta tentativa mostra o erro de intervalo esgotado
  await sortear.click();
  await expect(page.getByText('Todos os números deste intervalo já foram sorteados')).toBeVisible();

  // Resetar zera a contagem
  await page.getByRole('button', { name: /Resetar/ }).click();
  await expect(page.getByText('Sorteados: 0 / 5')).toBeVisible();
  await expect(page.locator('.numero-item')).toHaveCount(0);
});
