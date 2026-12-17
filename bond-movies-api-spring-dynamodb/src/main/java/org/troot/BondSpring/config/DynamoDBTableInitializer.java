package org.troot.BondSpring.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.troot.BondSpring.entity.BondMovie;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.CreateTableEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.EnhancedGlobalSecondaryIndex;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableRequest;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughput;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;

@Component
public class DynamoDBTableInitializer {

  private static final Logger logger = LoggerFactory.getLogger(DynamoDBTableInitializer.class);
  private static final String TABLE_NAME = "BondMovies";
  private static final String GSI_NAME = "SortByOrder";

  private final DynamoDbClient dynamoDbClient;
  private final DynamoDbEnhancedClient enhancedClient;

  public DynamoDBTableInitializer(DynamoDbClient dynamoDbClient, DynamoDbEnhancedClient enhancedClient) {
    this.dynamoDbClient = dynamoDbClient;
    this.enhancedClient = enhancedClient;
  }

  @PostConstruct
  public void ensureTableExists() {
    DynamoDbTable<BondMovie> table = enhancedClient.table(TABLE_NAME, TableSchema.fromBean(BondMovie.class));
    try {
      ProvisionedThroughput throughput = ProvisionedThroughput.builder()
          .readCapacityUnits(10L)
          .writeCapacityUnits(1L)
          .build();

      EnhancedGlobalSecondaryIndex gsi = EnhancedGlobalSecondaryIndex.builder()
          .indexName(GSI_NAME)
          .projection(Projection.builder().projectionType(ProjectionType.ALL).build())
          .provisionedThroughput(throughput)
          .build();

      table.createTable(CreateTableEnhancedRequest.builder()
          .provisionedThroughput(throughput)
          .globalSecondaryIndices(gsi)
          .build());

      dynamoDbClient.waiter().waitUntilTableExists(
          DescribeTableRequest.builder().tableName(TABLE_NAME).build());
      logger.info("Created DynamoDB table {}", TABLE_NAME);
    } catch (ResourceInUseException e) {
      logger.info("DynamoDB table {} already exists", TABLE_NAME);
    }
  }
}
