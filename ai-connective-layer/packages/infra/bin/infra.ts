// packages/infra/bin/infra.ts
import * as cdk from 'aws-cdk-lib';
import { IngestionStack } from '../lib/ingestion-stack';

const app = new cdk.App();
new IngestionStack(app, 'IngestionStack', {
  env: {
    account: '000000000000', // LocalStack default account
    region: 'us-east-1'      // LocalStack default region
  }
});