# AWS environment

Fargate, RDS, S3, Secrets Manager and Bedrock, created and destroyed with one command.

> **Status:** the code passes `terraform validate`. It has not been applied to a real account yet.

## First time

1. In the AWS account: MFA on the root user, a user in IAM Identity Center, and access to the chosen models in Bedrock.
2. With an administrator session, create the state bucket, the GitHub deploy role and the budget alert:

   ```bash
   cd infra/terraform/bootstrap
   terraform init
   terraform apply -var budget_email=<your e-mail>
   ```

   The state of this step stays in the folder and is ignored by Git. Keep it.
3. In GitHub, create the repository variable `AWS_DEPLOY_ROLE_ARN` with the `deploy_role_arn` output.
4. Install the [Session Manager plugin](https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager-working-with-install-plugin.html), used by the tunnels.

## Each demo

```bash
make up CHAT_MODEL=<Bedrock model or inference profile id>
make tunnel-knowledge        # http://localhost:8080
make tunnel-triage           # http://localhost:8082, in another terminal
make api-key                 # value of CASEBASE_API_KEY
make down                    # do not forget
```

Load cases through the tunnel with `github-importer load`. Publishing `repo.updated` or `ticket.opened` from outside is not possible, because Kafka is not reachable; use `POST /admin/reindex` after loading a code map.

`TF_VAR_chat_model_prices='{"input":1,"output":5}'` makes the cost of each triage appear. Use the values of the Bedrock price page.

## After make down

Only the state bucket, the deploy role and the budget remain. Check *Billing > Bills* the next day.
