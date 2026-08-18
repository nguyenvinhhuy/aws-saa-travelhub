terraform {
  required_version = ">= 1.15.0"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
  }
}

provider "aws" {
  region = var.aws_region
}

# Region phụ để dựng "trang bảo trì" tĩnh — mô phỏng site dự phòng ở xa
# region chính, đúng ý nghĩa DR (khác hẳn Multi-AZ, vẫn trong 1 region).
provider "aws" {
  alias  = "dr"
  region = var.dr_region
}
