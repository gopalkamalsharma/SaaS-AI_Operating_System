# 🧠 COGNITIVE REPO CONNECT CONTROL PANEL
> **Autonomous Event Monitoring Subsystem Layer**

Cognitive Repo Connect is an enterprise-grade, localized Retrieval-Augmented Generation (RAG) platform. It ingests real-time GitHub webhooks through an AWS SQS queue broker, performs semantic text chunking, computes deep neural vector embeddings locally via `nomic-embed-text`, and indexes them into a persistent PostgreSQL `pgvector` warehouse. 

An asynchronous Java 21 engine leverages a local `mistral` LLM to synthesize fresh events against historical log profiles, broadcasting live engineering summaries straight to a Next.js UI dashboard using Server-Sent Events (SSE).

---

## 🏗️ System Architecture

The application functions across a modular monorepo workspace containing four main service units:

* **`postgres_vector`**: A transactional PG16 engine handling structural relational records and high-dimensional semantic vector indexing utilizing the `<=>` Cosine distance operator.
* **`aws_localstack`**: A persistent mock cloud wrapper hosting the isolated message queue pipeline (`WebhookQueue`).
* **`backend_worker`**: A multi-threaded Spring Boot Java 21 ingestion broker handling Jackson node navigation parser logic, Ollama interface routines, and transactional repository persistence states.
* **`frontend_dashboard`**: A clean, reactive Next.js client console optimized for processing dynamic Server-Sent Event streams.

---

## 🛠️ Local Infrastructure Setup

### 📋 Prerequisites
Ensure your machine is equipped with the following dependencies before proceeding:
* **Docker Desktop** (with Compose V2 enabled)
* **Java 21 JDK** (GraalVM or Eclipse Temurin)
* **Apache Maven 3.9+**
* **AWS CLI** (Configured with dummy mock keys for LocalStack)

---

## 🚀 Step-by-Step Deployment Guide

### 1. Boot up Infrastructure Containers
Spin up your data storage, messaging broker, and AI core container layers in the background:
```bash
docker compose up -d postgres_vector localstack ollama
2. Pull foundational Local AI Models
Initialize your localized neural weights directly inside your active Ollama workspace container context:

Bash
# Pull down the semantic vector embedding matrix model
docker exec -it ollama ollama pull nomic-embed-text

# Pull down the localized contextual synthesis conversational model
docker exec -it ollama ollama pull mistral
3. Initialize Production Storage & SQS Pipelines
Execute these foundational configuration scripts sequentially from your host machine terminal to lock in systemic references:

Bash
# A. Provision the core RAG relational tracking database namespace
docker exec -it postgres_vector psql -U postgres -d postgres -c "CREATE DATABASE intelligence_layer;"
docker exec -it postgres_vector psql -U postgres -d intelligence_layer -c "CREATE EXTENSION IF NOT EXISTS vector;"

# B. Build your persistent LocalStack SQS messaging line
aws sqs create-queue \
  --queue-name WebhookQueue \
  --endpoint-url=http://localhost:4566 \
  --profile localstack \
  --region us-east-1
4. Build and Launch the Java Backend Worker
Step into your backend workspace, compile optimization artifacts via Maven, and bring your background consumer service live:

Bash
# Navigate to the core service module
cd ai-connective-layer/apps/backend

# Compile clean production jar layers
mvn clean package -DskipTests

# Drop back to root and spin up the backend container
cd ../../..
docker compose up -d --build backend_worker
5. Launch the Next.js Web Dashboard
Install client packages and run your Next.js application server in development mode:

Bash
cd ai-connective-layer/apps/frontend
npm install
npm run dev
Open http://localhost:3000 in your browser. Your live Neural Stack Dashboard Viewport is fully active and listening!

🧪 Simulating Webhook Ingestion Payloads
To watch your telemetry metrics charts and repository button lists update completely dynamically in real time, push a raw mock GitHub webhook string into your message queue broker:

Bash
aws sqs send-message \
  --queue-url http://localhost:4566/000000000000/WebhookQueue \
  --message-body '{"source":"github","payload":{"action":"opened","pull_request":{"title":"Merge pull request #7 from dev","body":"Added pgvector support"},"repository":{"full_name":"gopalkamalsharma/Jenkins-WebApp"}}}' \
  --endpoint-url http://localhost:4566 \
  --profile localstack \
  --region us-east-1
📊 Database Inspection Utilities
If you ever need to inspect internal relational storage records or vector index lengths directly, connect directly to your persistent storage catalog:

Bash
docker exec -it postgres_vector psql -U postgres -d intelligence_layer
webhook_events: Relational parent log tracking raw baseline JSON payloads.

event_chunks: High-performance semantic registry tracking data fragments, processing timestamps, and the calculated repo_name dimensions.