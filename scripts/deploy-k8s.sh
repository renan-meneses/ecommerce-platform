#!/bin/bash
set -euo pipefail

echo "Deploying E-Commerce Platform to Kubernetes..."

kubectl apply -k k8s/

echo "Waiting for deployments to be ready..."
kubectl wait --namespace=ecommerce \
  --for=condition=ready pod \
  --selector=app=ecommerce-app \
  --timeout=300s

echo "Deployment complete!"
echo "API available at: http://localhost:80"
echo ""
echo "To port-forward:"
echo "  kubectl port-forward -n ecommerce svc/ecommerce-app 8080:80"
echo ""
echo "To check status:"
echo "  kubectl get all -n ecommerce"
