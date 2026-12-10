import { Page, expect } from '@playwright/test';

/** Gera um e-mail diferente a cada execução, para os testes não dependerem do estado do banco. */
export function emailUnico(): string {
  return `e2e-${Date.now()}-${Math.floor(Math.random() * 100000)}@teste.com`;
}

/** Cria uma conta pela tela de cadastro e espera o redirecionamento para o login. */
export async function cadastrar(page: Page, email: string, senha: string): Promise<void> {
  await page.goto('/cadastro');
  await page.locator('#email').fill(email);
  await page.locator('#senha').fill(senha);
  await page.getByRole('button', { name: 'Criar Conta' }).click();
  await expect(page.getByText('Conta criada com sucesso')).toBeVisible();
  await expect(page).toHaveURL(/\/login$/);
}

/** Faz login pela tela e espera chegar na página de sorteio. */
export async function entrar(page: Page, email: string, senha: string): Promise<void> {
  await page.locator('#email').fill(email);
  await page.locator('#senha').fill(senha);
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).toHaveURL(/\/sorteio$/);
}
