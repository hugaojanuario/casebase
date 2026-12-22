terraform {
  required_version = ">= 1.10"

  required_providers {
    datadog = {
      source  = "DataDog/datadog"
      version = "~> 3.70"
    }
  }
}

# Credentials come from DD_API_KEY and DD_APP_KEY.
provider "datadog" {
  api_url = "https://api.${var.datadog_site}/"
}
