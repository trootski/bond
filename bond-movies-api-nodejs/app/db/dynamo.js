const https = require('https');
const { DynamoDBClient, DescribeTableCommand, ListTablesCommand } = require('@aws-sdk/client-dynamodb');
const { DynamoDBDocumentClient } = require('@aws-sdk/lib-dynamodb');
const { promisify } = require('util');

const setTimeoutAsync = promisify(setTimeout);

const createDynamoDBClient = (config) => {
  const clientConfig = {
    endpoint: config.get('dynamodb:dynamoDBEndpoint'),
    region: config.get('dynamodb:region') || 'us-east-1',
    disableHostPrefix: true,
  };

  const accessKeyId = config.get('dynamodb:accessKeyId');
  const secretAccessKey = config.get('dynamodb:secretAccessKey');
  if (accessKeyId && secretAccessKey) {
    clientConfig.credentials = { accessKeyId, secretAccessKey };
  }

  if (config.get('dynamodb:trustAllCertificates')) {
    clientConfig.requestHandler = {
      httpsAgent: new https.Agent({ rejectUnauthorized: false }),
    };
  }

  return new DynamoDBClient(clientConfig);
};

const checkDescribeTable = async ({ dynamodb, logger }) => {
  const command = new DescribeTableCommand({ TableName: 'BondMovies' });
  const movieTable = await dynamodb.send(command);
  return movieTable;
};

const checkListTables = async ({ dynamodb, logger }) => {
  const command = new ListTablesCommand({});
  await dynamodb.send(command);
};

const getDocumentClient = async ({ config, logger, waitForTable = true }) => {
  do {
    try {
      const dynamodb = createDynamoDBClient(config);

      const documentClient = DynamoDBDocumentClient.from(dynamodb, {
        marshallOptions: {
          convertEmptyValues: true,
          removeUndefinedValues: true,
        },
      });

      if (waitForTable) {
        await checkDescribeTable({ dynamodb, logger });
      } else {
        await checkListTables({ dynamodb, logger });
      }
      return documentClient;
    } catch (err) {
      logger.error({ msg: 'HOST_WAIT_INFO', err });
      await setTimeoutAsync(config.get('app:dbCheckTimeout'));
    }
  } while (true);
};

const getDynamoDBClient = async ({ config, logger, waitForTable = true }) => {
  do {
    try {
      const dynamodb = createDynamoDBClient(config);

      if (waitForTable) {
        await checkDescribeTable({ dynamodb, logger });
      } else {
        await checkListTables({ dynamodb, logger });
      }
      return dynamodb;
    } catch (err) {
      logger.error({ msg: 'HOST_WAIT_INFO', err });
      await setTimeoutAsync(1000);
    }
  } while (true);
};

module.exports = {
  getDynamoDBClient,
  getDocumentClient,
};
