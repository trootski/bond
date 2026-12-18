package org.troot.processqueuespringsqs.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.client.config.SdkAdvancedClientOption;
import software.amazon.awssdk.http.SdkHttpConfigurationOption;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;
import software.amazon.awssdk.services.sqs.SqsAsyncClientBuilder;
import software.amazon.awssdk.services.sqs.model.CreateQueueRequest;
import software.amazon.awssdk.utils.AttributeMap;

import java.net.URI;

@Configuration
public class SqsConfig {

    private static final Logger log = LoggerFactory.getLogger(SqsConfig.class);

    @Value("${app.sqs.endpoint}")
    private String sqsEndpoint;

    @Value("${app.sqs.region:us-east-1}")
    private String awsRegion;

    @Value("${app.sqs.accessKey:}")
    private String awsAccessKey;

    @Value("${app.sqs.secretKey:}")
    private String awsSecretKey;

    @Value("${app.sqs.trustAllCertificates:false}")
    private boolean trustAllCertificates;

    @Value("${app.sqs.queueName}")
    private String queueName;

    @Bean
    public SqsAsyncClient sqsAsyncClient() {
        AwsCredentialsProvider credentialsProvider =
                (awsAccessKey != null && !awsAccessKey.isBlank() && awsSecretKey != null && !awsSecretKey.isBlank())
                        ? StaticCredentialsProvider.create(AwsBasicCredentials.create(awsAccessKey, awsSecretKey))
                        : DefaultCredentialsProvider.create();

        SqsAsyncClientBuilder builder = SqsAsyncClient.builder()
                .endpointOverride(URI.create(sqsEndpoint))
                .region(Region.of(awsRegion))
                .credentialsProvider(credentialsProvider)
                .overrideConfiguration(ClientOverrideConfiguration.builder()
                        .putAdvancedOption(SdkAdvancedClientOption.DISABLE_HOST_PREFIX_INJECTION, true)
                        .build());

        if (trustAllCertificates) {
            builder.httpClient(NettyNioAsyncHttpClient.builder().buildWithDefaults(
                    AttributeMap.builder()
                            .put(SdkHttpConfigurationOption.TRUST_ALL_CERTIFICATES, Boolean.TRUE)
                            .build()));
        }

        return builder.build();
    }

    @Bean
    public QueueInitializer queueInitializer(SqsAsyncClient sqsAsyncClient) {
        return new QueueInitializer(sqsAsyncClient, queueName);
    }

    public static class QueueInitializer {

        private final SqsAsyncClient sqsAsyncClient;
        private final String queueName;

        public QueueInitializer(SqsAsyncClient sqsAsyncClient, String queueName) {
            this.sqsAsyncClient = sqsAsyncClient;
            this.queueName = queueName;
        }

        @PostConstruct
        public void ensureQueueExists() {
            var response = sqsAsyncClient.createQueue(
                    CreateQueueRequest.builder().queueName(queueName).build()
            ).join();
            log.info("Ensured SQS queue '{}' exists at {}", queueName, response.queueUrl());
        }
    }
}
