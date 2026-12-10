import { test, expect } from '@playwright/test';
import { cadastrar, emailUnico, entrar } from './utils';

// E2E 2: a página de sorteio só abre para quem está logado.
test('sorteio exige login: senha errada é recusada e o logout bloqueia o acesso de novo', async ({ page }) => {
  // Sem login, /sorteio volta para o login
  await page.goto('/sorteio');
  await expect(page).toHaveURL(/\/login$/);

  const email = emailUnico();
  await cadastrar(page, email, 'segredo123');

  // Senha errada: continua no login e mostra o erro vindo do backend
  await page.locator('#email').fill(email);
  await page.locator('#senha').fill('senha-errada');
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page.getByText('E-mail ou senha incorretos')).toBeVisible();
  await expect(page).toHaveURL(/\/login$/);

  // Senha certa: entra
  await entrar(page, email, 'segredo123');

  // Sair: volta para o login e /sorteio fica bloqueado de novo
  await page.getByRole('button', { name: 'Sair' }).click();
  await expect(page).toHaveURL(/\/login$/);
  await page.goto('/sorteio');
  await expect(page).toHaveURL(/\/login$/);
});
