# One entry point across the three toolchains (pnpm, Gradle, uv).
.DEFAULT_GOAL := help

.PHONY: help setup infra-up infra-down dev-web dev-api dev-collector dev-ai storybook gen lint build test test-e2e

help: ## Show available targets
	@grep -E '^[a-zA-Z_-]+:.*?## ' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-15s\033[0m %s\n", $$1, $$2}'

setup: ## Install all dependencies
	corepack enable && pnpm install
	pnpm --filter @dbmind/web exec playwright install chromium
	cd apps/ai && uv sync
	./gradlew --quiet help

infra-up: ## Start Postgres, Redis, Mailpit and sample target databases
	docker compose -f infra/docker/compose.yml up -d

infra-down: ## Stop local infrastructure
	docker compose -f infra/docker/compose.yml down

dev-web: ## Run the web app (http://localhost:5173)
	pnpm --filter @dbmind/web dev

dev-api: ## Run the API (http://localhost:8080)
	./gradlew :apps:api:bootRun

dev-collector: ## Run the collector worker
	./gradlew :apps:collector:bootRun

dev-ai: ## Run the AI service (http://localhost:8000)
	cd apps/ai && uv run fastapi dev src/dbmind_ai/main.py

storybook: ## Run Storybook for the design system (http://localhost:6006)
	pnpm storybook

gen: ## Regenerate API clients from contracts/openapi
	pnpm gen:api

lint: ## Lint and check formatting
	pnpm lint
	pnpm format:check

build: ## Build everything
	pnpm build
	./gradlew build -x test

test: ## Run all tests
	pnpm test
	./gradlew test
	cd apps/ai && uv run pytest

test-e2e: ## Run Playwright end-to-end tests
	pnpm test:e2e
