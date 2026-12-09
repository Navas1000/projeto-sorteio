#!/usr/bin/env bash
# Sobe o projeto inteiro no Minikube: imagens, banco, backend, 3 frontends e Ingress.
# Uso (na raiz do repositório, com o Minikube já iniciado):  bash k8s/deploy.sh
set -euo pipefail
cd "$(dirname "$0")/.."

NS=projeto-sorteio

echo "==> Habilitando o Ingress NGINX do Minikube"
minikube addons enable ingress
kubectl -n ingress-nginx wait --for=condition=ready pod \
  -l app.kubernetes.io/component=controller --timeout=300s

echo "==> Construindo as imagens dentro do Docker do Minikube"
eval "$(minikube docker-env)"
docker build -t projeto-sorteio-backend:1.0 backend
docker build -t projeto-sorteio-frontend:1.0 frontend

echo "==> Aplicando os manifestos"
kubectl apply -f k8s/00-namespace.yaml
kubectl -n "$NS" create configmap mysql-init \
  --from-file=v1.sql=database/v1.sql --dry-run=client -o yaml | kubectl apply -f -
# Logo após habilitar o Ingress, o webhook de validação dele pode demorar alguns segundos: tenta de novo
for tentativa in 1 2 3 4 5; do
  if kubectl apply -f k8s/; then break; fi
  if [ "$tentativa" -eq 5 ]; then echo "Falha ao aplicar os manifestos"; exit 1; fi
  echo "Tentando aplicar de novo em 10 s..."; sleep 10
done

echo "==> Aguardando os pods ficarem prontos"
kubectl -n "$NS" rollout status deployment/mysql --timeout=300s
kubectl -n "$NS" rollout status deployment/backend --timeout=300s
kubectl -n "$NS" rollout status deployment/frontend --timeout=300s

kubectl -n "$NS" get pods -o wide
kubectl -n "$NS" get ingress

cat <<'MSG'

Pronto! Para acessar pelo navegador, deixe rodando em outro terminal:
  kubectl -n ingress-nginx port-forward svc/ingress-nginx-controller 8080:80
e abra http://localhost:8080
MSG
