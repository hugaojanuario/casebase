# 11. AWS network without a NAT gateway

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

The tasks must reach Bedrock, ECR, Secrets Manager and Docker Hub. The usual design puts them in private subnets behind a NAT gateway, which charges by the hour even when idle. A load balancer does too.

## Decision

- Tasks run in public subnets with a public IP, used only to go out.
- The security group accepts traffic only from the same group. **Nothing** comes in from the internet.
- There is no load balancer. The demo is reached by port forwarding with SSM (`make tunnel-knowledge`), which requires AWS credentials.
- S3 goes through a gateway endpoint, which is free. The database is not public.

## Alternatives considered

- **NAT gateway:** the standard for production, and the largest fixed cost of a small environment.
- **Interface endpoints:** no public IP, but one is charged by the hour for each AWS service and zone, and Docker Hub would still be out of reach.
- **Load balancer with TLS:** needed for a public product. Here it would add cost and expose a demo protected by a single API key.

## Consequences

- **Positive:** almost no fixed cost, and no public entry point to protect.
- **Negative:** a wrong rule in the security group would expose a task directly, so the group is defined only in Terraform.
