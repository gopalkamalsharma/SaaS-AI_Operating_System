// apps/ingestion-service/index.ts
const { SQSClient, SendMessageCommand } = require("@aws-sdk/client-sqs");
const process = require("process");

type APIGatewayProxyEvent = import("aws-lambda").APIGatewayProxyEvent;
type APIGatewayProxyResult = import("aws-lambda").APIGatewayProxyResult;

// Point to LocalStack edge if running locally, otherwise default to AWS production
const isLocal = process.env.AWS_SAM_LOCAL || process.env.LOCALSTACK_HOSTNAME;

const sqs = new SQSClient({
  endpoint: isLocal ? `http://${process.env.LOCALSTACK_HOSTNAME || 'localhost'}:4566` : undefined,
  region: process.env.AWS_REGION || "us-east-1",
});

exports.handler = async (event: APIGatewayProxyEvent): Promise<APIGatewayProxyResult> => {
  try {
    const queueUrl = process.env.QUEUE_URL;
    if (!queueUrl) throw new Error("QUEUE_URL environment variable is missing.");

    const body = event.body ? JSON.parse(event.body) : {};
    const source = event.headers && event.headers["x-github-event"] ? "github" : "linear";

    // Build internal unified execution metadata payload
    const messagePayload = {
      source,
      receivedAt: new Date().toISOString(),
      payload: body,
    };

    // Forward straight to SQS buffer
    await sqs.send(new SendMessageCommand({
      QueueUrl: queueUrl,
      MessageBody: JSON.stringify(messagePayload),
    }));

    return {
      statusCode: 202,
      body: JSON.stringify({ status: "Accepted", message: "Payload buffered successfully." }),
    };
  } catch (error: any) {
    console.error("Ingestion Error: ", error);
    return {
      statusCode: 500,
      body: JSON.stringify({ error: error.message }),
    };
  }
};