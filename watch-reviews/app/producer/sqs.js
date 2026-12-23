const https = require('https');
const { CreateQueueCommand, SendMessageCommand, SQSClient } = require('@aws-sdk/client-sqs');
const { fromNodeProviderChain } = require('@aws-sdk/credential-providers');

const createSqsProducer = ({ config, name }) => {
  // The emulator issues new credentials when it restarts, so each send uses a new
  // client and re-reads the credentials file rather than retrying with stale ones.
  const createClient = () => new SQSClient({
    credentials: fromNodeProviderChain({ ignoreCache: true }),
    endpoint: config.get('sqs:endpoint'),
    region: config.get('sqs:region'),
    useQueueUrlAsEndpoint: false,
    ...(config.get('sqs:trust_all_certificates') && {
      requestHandler: { httpsAgent: new https.Agent({ rejectUnauthorized: false }) },
    }),
  });

  return {
    close: async () => {},
    publish: async review => {
      const client = createClient();
      try {
        // CreateQueue returns the existing queue's URL if the worker made it first.
        const { QueueUrl } = await client.send(new CreateQueueCommand({ QueueName: name }));
        await client.send(new SendMessageCommand({ QueueUrl, MessageBody: JSON.stringify(review) }));
      } finally {
        client.destroy();
      }
    },
  };
};

module.exports = createSqsProducer;
