// packages/infra/lib/ingestion-stack.ts
import * as cdk from 'aws-cdk-lib';
import * as apigateway from 'aws-cdk-lib/aws-apigateway';
import * as sqs from 'aws-cdk-lib/aws-sqs';
import * as lambda from 'aws-cdk-lib/aws-lambda';

export class IngestionStack extends cdk.Stack {
  constructor(scope: cdk.App, id: string, props?: cdk.StackProps) {
    super(scope, id, props);

    const dlq = new sqs.Queue(this, 'WebhookDLQ');

    const webhookQueue = new sqs.Queue(this, 'WebhookQueue', {
      deadLetterQueue: { queue: dlq, maxReceiveCount: 3 },
      visibilityTimeout: cdk.Duration.seconds(30)
    });

    const edgeLambda = new lambda.Function(this, 'EdgeReceiver', {
      runtime: lambda.Runtime.NODEJS_20_X,
      handler: 'index.handler',
      code: lambda.Code.fromAsset('../../apps/ingestion-service/dist'), // Adjusted path to step out to monorepo root
      environment: { QUEUE_URL: webhookQueue.queueUrl }
    });

    webhookQueue.grantSendMessages(edgeLambda);

    const api = new apigateway.RestApi(this, 'WebhookApi');
    api.root.addMethod('POST', new apigateway.LambdaIntegration(edgeLambda));
  }
}