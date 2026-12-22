# AWS demo: up creates everything, down destroys everything. Needs AWS credentials in the environment.
SHELL     := /bin/bash
REGION    ?= us-east-1
TF        := terraform -chdir=infra/terraform
ACCOUNT    = $(shell aws sts get-caller-identity --query Account --output text)
REGISTRY   = $(ACCOUNT).dkr.ecr.$(REGION).amazonaws.com
CLUSTER    = casebase-demo
SERVICES  := knowledge/knowledge-api knowledge/knowledge-worker triage/triage-service

export AWS_REGION := $(REGION)
export TF_VAR_region := $(REGION)
export TF_VAR_chat_model := $(CHAT_MODEL)

.PHONY: up down init images tunnel-knowledge tunnel-triage api-key

up: init ## make up CHAT_MODEL=<Bedrock model id>
	@test -n "$(CHAT_MODEL)" || { echo "Usage: make up CHAT_MODEL=<Bedrock model id>"; exit 1; }
	$(TF) apply -auto-approve -target=module.ecr
	$(MAKE) images
	$(TF) apply -auto-approve

down: init
	$(TF) destroy -auto-approve -var chat_model=unused

init:
	$(TF) init -input=false -reconfigure -backend-config="bucket=casebase-tfstate-$(ACCOUNT)" -backend-config="region=$(REGION)"

images:
	aws ecr get-login-password | docker login --username AWS --password-stdin $(REGISTRY)
	@set -e; for module in $(SERVICES); do \
		image=$(REGISTRY)/casebase/$$(basename $$module):latest; \
		docker build --platform linux/arm64 --build-arg MODULE=$$module -t $$image . ; \
		docker push $$image; \
	done

# The services accept nothing from the internet. These open a tunnel through SSM instead.
tunnel-knowledge: SERVICE = knowledge-api
tunnel-knowledge: PORT = 8080
tunnel-triage: SERVICE = triage-service
tunnel-triage: PORT = 8082
tunnel-knowledge tunnel-triage:
	@task=$$(aws ecs list-tasks --cluster $(CLUSTER) --service-name $(SERVICE) --query 'taskArns[0]' --output text); \
	runtime=$$(aws ecs describe-tasks --cluster $(CLUSTER) --tasks $$task \
		--query "tasks[0].containers[?name=='$(SERVICE)'].runtimeId | [0]" --output text); \
	aws ssm start-session --target ecs:$(CLUSTER)_$${task##*/}_$$runtime \
		--document-name AWS-StartPortForwardingSession \
		--parameters '{"portNumber":["$(PORT)"],"localPortNumber":["$(PORT)"]}'

api-key:
	@aws secretsmanager get-secret-value --secret-id casebase-demo/api-key --query SecretString --output text
