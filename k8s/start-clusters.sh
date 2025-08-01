#!/bin/bash

set -e

CLOUD_INIT_FILE="multipass.yaml"
USER="ubuntu"

echo "Launching Multipass VMs..."
multipass launch --cpus 2 --memory 3G --disk 15G --name master-node --cloud-init "$CLOUD_INIT_FILE"
multipass launch --cpus 2 --memory 3G --disk 15G --name agent-worker-1 --cloud-init "$CLOUD_INIT_FILE"
multipass launch --cpus 2 --memory 3G --disk 15G --name agent-worker-2 --cloud-init "$CLOUD_INIT_FILE"

echo "Waiting for IPs..."
sleep 5

MASTER_IP=$(multipass info master-node | grep IPv4 | awk '{ print $2 }')
AGENT_IP_1=$(multipass info agent-worker-1 | grep IPv4 | awk '{ print $2 }')
AGENT_IP_2=$(multipass info agent-worker-2 | grep IPv4 | awk '{ print $2 }')

echo "Master IP: $MASTER_IP"
echo "Agent IP 1: $AGENT_IP_1"
echo "Agent IP 2: $AGENT_IP_2"

echo "Installing k3s on master-node..."
k3sup install --ip "$MASTER_IP" --user "$USER" --k3s-extra-args "--cluster-init --disable=traefik"

echo "Joining agent-worker to the cluster..."
k3sup join --ip "$AGENT_IP_1" --user "$USER" --server-ip "$MASTER_IP" --server-user "$USER"
k3sup join --ip "$AGENT_IP_2" --user "$USER" --server-ip "$MASTER_IP" --server-user "$USER"

echo "Exporting kubeconfig..."
export KUBECONFIG=$PWD/kubeconfig
echo "KUBECONFIG exported to $KUBECONFIG"
