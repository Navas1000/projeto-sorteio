import { test, expect } from '@playwright/test';

// E2E 3: o Ingress NGINX distribui as requisições entre os 3 pods do frontend.
// Cada pod responde o próprio nome em /pod (configurado no frontend/nginx.conf).
test('ingress balanceia as requisições entre os 3 pods do frontend', async ({ request }) => {
  const pods = new Set<string>();
  for (let i = 0; i < 30; i++) {
    const resposta = await request.get('/pod');
    expect(resposta.ok()).toBeTruthy();
    pods.add((await resposta.text()).trim());
  }
  console.log('Pods que responderam:', [...pods]);
  expect(pods.size).toBe(3);
});
