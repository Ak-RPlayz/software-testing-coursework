
package de.campusshop.dispatch.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import static org.assertj.core.api.Assertions.assertThat;

class AwsClientsConfigTest {

    private AwsClientsConfig config;

    @BeforeEach
    void setUp() {

        DispatchProperties properties =
                new DispatchProperties(
                        new DispatchProperties.Archive(
                                "test-bucket"
                        ),
                        new DispatchProperties.Shipments(
                                "test-table"
                        ),
                        new DispatchProperties.Aws(
                                "http://localhost:4566",
                                "eu-central-1",
                                "test-access-key",
                                "test-secret-key"
                        )
                );

        config = new AwsClientsConfig(properties);
    }

    @Test
    void createsConfiguredS3Client() {

        try (S3Client client = config.s3Client()) {

            assertThat(client).isNotNull();

            assertThat(
                    client.serviceClientConfiguration()
                            .region()
            ).isEqualTo(Region.EU_CENTRAL_1);

            var credentials =
                    client.serviceClientConfiguration()
                            .credentialsProvider()
                            .resolveIdentity()
                            .join();

            assertThat(credentials.accessKeyId())
                    .isEqualTo("test-access-key");

            assertThat(credentials.secretAccessKey())
                    .isEqualTo("test-secret-key");
        }
    }

    @Test
    void createsConfiguredDynamoDbClient() {

        try (DynamoDbClient client =
                     config.dynamoDbClient()) {

            assertThat(client).isNotNull();

            assertThat(
                    client.serviceClientConfiguration()
                            .region()
            ).isEqualTo(Region.EU_CENTRAL_1);

            var credentials =
                    client.serviceClientConfiguration()
                            .credentialsProvider()
                            .resolveIdentity()
                            .join();

            assertThat(credentials.accessKeyId())
                    .isEqualTo("test-access-key");

            assertThat(credentials.secretAccessKey())
                    .isEqualTo("test-secret-key");
        }
    }
}
