
package de.campusshop.dispatch.repository;

import de.campusshop.dispatch.config.DispatchProperties;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.ShipmentState;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.dynamodb.paginators.QueryIterable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class DynamoShipmentRepositoryTest {

    private DynamoDbClient dynamo;
    private DynamoShipmentRepository repository;

    private static final String TABLE = "test-table";
    private static final String REF = "shipment-001";
    private static final String MANIFEST = "manifest-001";
    private static final String CARRIER = "carrier-001";

    @BeforeEach
    void setUp() {

        dynamo = mock(DynamoDbClient.class);

        DispatchProperties properties = new DispatchProperties(
                new DispatchProperties.Archive("test-bucket"),
                new DispatchProperties.Shipments(TABLE),
                null
        );

        repository = new DynamoShipmentRepository(
                dynamo, properties
        );
    }

    private ShipmentItem sampleShipment() {

        return new ShipmentItem(
                REF,
                MANIFEST,
                CARRIER,
                LocalDate.parse("2026-11-20"),
                Instant.parse("2026-11-20T09:15:00Z"),
                ShipmentState.REGISTERED,
                2,
                new BigDecimal("16.99"),
                "manifests/carrier/shipment.json"
        );
    }

    private AttributeValue s(String value) {
        return AttributeValue.builder().s(value).build();
    }

    private AttributeValue n(String value) {
        return AttributeValue.builder().n(value).build();
    }

    private Map<String, AttributeValue> sampleAttributes() {

        return Map.of(
                "shipmentRef", s(REF),
                "manifestNo", s(MANIFEST),
                "carrierId", s(CARRIER),
                "dispatchDate", s("2026-11-20"),
                "registeredAt", s("2026-11-20T09:15:00Z"),
                "state", s("REGISTERED"),
                "parcelCount", n("2"),
                "totalCharge", n("16.99"),
                "manifestKey", s(
                        "manifests/carrier/shipment.json")
        );
    }

    @Test
    void storesAllRequiredShipmentAttributes() {

        repository.put(sampleShipment());

        ArgumentCaptor<PutItemRequest> captor =
                ArgumentCaptor.forClass(PutItemRequest.class);

        verify(dynamo).putItem(captor.capture());

        PutItemRequest request = captor.getValue();

        assertThat(request.tableName()).isEqualTo(TABLE);

        assertThat(request.item())
                .containsExactlyInAnyOrderEntriesOf(
                        sampleAttributes()
                );

        verifyNoMoreInteractions(dynamo);
    }

    @Test
    void retrievesAndMapsExistingShipment() {

        when(dynamo.getItem(any(GetItemRequest.class)))
                .thenReturn(GetItemResponse.builder()
                        .item(sampleAttributes())
                        .build());

        assertThat(repository.get(REF))
                .contains(sampleShipment());

        ArgumentCaptor<GetItemRequest> captor =
                ArgumentCaptor.forClass(GetItemRequest.class);

        verify(dynamo).getItem(captor.capture());

        GetItemRequest request = captor.getValue();

        assertThat(request.tableName()).isEqualTo(TABLE);

        assertThat(request.key())
                .containsExactlyEntriesOf(
                        Map.of("shipmentRef", s(REF))
                );

        assertThat(request.consistentRead()).isTrue();
    }

    @Test
    void returnsEmptyForMissingShipment() {

        when(dynamo.getItem(any(GetItemRequest.class)))
                .thenReturn(GetItemResponse.builder().build());

        assertThat(repository.get(REF)).isEmpty();
    }

    @Test
    void detectsExistingManifestUsingCorrectIndex() {

        when(dynamo.query(any(QueryRequest.class)))
                .thenReturn(QueryResponse.builder()
                        .items(List.of(sampleAttributes()))
                        .build());

        assertThat(repository.manifestExists(MANIFEST))
                .isTrue();

        ArgumentCaptor<QueryRequest> captor =
                ArgumentCaptor.forClass(QueryRequest.class);

        verify(dynamo).query(captor.capture());

        QueryRequest request = captor.getValue();

        assertThat(request.tableName()).isEqualTo(TABLE);

        assertThat(request.indexName())
                .isEqualTo("manifest-index");

        assertThat(request.keyConditionExpression())
                .isEqualTo("manifestNo = :m");

        assertThat(request.expressionAttributeValues())
                .containsExactlyEntriesOf(
                        Map.of(":m", s(MANIFEST))
                );

        assertThat(request.limit()).isEqualTo(1);

        verifyNoMoreInteractions(dynamo);
    }

    @Test
    void returnsFalseForUnknownManifest() {

        when(dynamo.query(any(QueryRequest.class)))
                .thenReturn(QueryResponse.builder()
                        .items(List.of())
                        .build());

        assertThat(repository.manifestExists(MANIFEST))
                .isFalse();
    }

    @Test
    void listsCarrierShipmentsUsingAscendingIndexQuery() {

        when(dynamo.queryPaginator(any(QueryRequest.class)))
                .thenAnswer(invocation ->
                        new QueryIterable(
                                dynamo,
                                invocation.getArgument(0)
                        ));

        when(dynamo.query(any(QueryRequest.class)))
                .thenReturn(QueryResponse.builder()
                        .items(List.of(sampleAttributes()))
                        .build());

        assertThat(repository.listByCarrier(CARRIER))
                .containsExactly(sampleShipment());

        ArgumentCaptor<QueryRequest> captor =
                ArgumentCaptor.forClass(QueryRequest.class);

        verify(dynamo).queryPaginator(captor.capture());

        QueryRequest request = captor.getValue();

        assertThat(request.tableName()).isEqualTo(TABLE);

        assertThat(request.indexName())
                .isEqualTo("carrier-dispatch-index");

        assertThat(request.keyConditionExpression())
                .isEqualTo("carrierId = :c");

        assertThat(request.expressionAttributeValues())
                .containsExactlyEntriesOf(
                        Map.of(":c", s(CARRIER))
                );

        assertThat(request.scanIndexForward()).isTrue();

        verify(dynamo, never()).scan(any(ScanRequest.class));
    }

    @Test
    void returnsEmptyListForUnknownCarrier() {

        when(dynamo.queryPaginator(any(QueryRequest.class)))
                .thenAnswer(invocation ->
                        new QueryIterable(
                                dynamo,
                                invocation.getArgument(0)
                        ));

        when(dynamo.query(any(QueryRequest.class)))
                .thenReturn(QueryResponse.builder()
                        .items(List.of())
                        .build());

        assertThat(repository.listByCarrier(CARRIER))
                .isEmpty();
    }

    @Test
    void deletesCorrectShipmentUsingPrimaryKey() {

        repository.remove(REF);

        ArgumentCaptor<DeleteItemRequest> captor =
                ArgumentCaptor.forClass(DeleteItemRequest.class);

        verify(dynamo).deleteItem(captor.capture());

        assertThat(captor.getValue().tableName())
                .isEqualTo(TABLE);

        assertThat(captor.getValue().key())
                .containsExactlyEntriesOf(
                        Map.of("shipmentRef", s(REF))
                );

        verifyNoMoreInteractions(dynamo);
    }

    @Test
    void propagatesDatabaseWriteFailure() {

        when(dynamo.putItem(any(PutItemRequest.class)))
                .thenThrow(DynamoDbException.builder()
                        .statusCode(500)
                        .message("Database unavailable")
                        .build());

        assertThatThrownBy(() ->
                repository.put(sampleShipment()))
                .isInstanceOf(DynamoDbException.class);
    }
}

