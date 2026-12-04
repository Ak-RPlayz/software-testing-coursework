package de.campusshop.dispatch.repository;

import de.campusshop.dispatch.config.DispatchProperties;
import de.campusshop.dispatch.model.ShipmentItem;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import de.campusshop.dispatch.model.ShipmentState;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;

import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;

/**
 * DynamoDB implementation of {@link ShipmentRepository}. The table and both GSIs are pre-created by
 * the environment; never create them here. Use {@code GetItem} and {@code Query} only — no
 * {@code Scan}.
 *
 * <ul>
 *   <li>partition key {@code shipmentRef};</li>
 *   <li>{@code manifest-index}: partition key {@code manifestNo} (duplicate check);</li>
 *   <li>{@code carrier-dispatch-index}: partition key {@code carrierId}, sort key {@code dispatchDate}.</li>
 * </ul>
 *
 * <p>TODO (student): implement the five methods — see CW2 spec §4.2 and Appendix D.
 */
@Repository
@Profile("!inmemory")
public class DynamoShipmentRepository implements ShipmentRepository {

    static final String MANIFEST_INDEX = "manifest-index";
    static final String CARRIER_DISPATCH_INDEX = "carrier-dispatch-index";

    private final DynamoDbClient dynamo;
    private final String table;

    public DynamoShipmentRepository(DynamoDbClient dynamo, DispatchProperties properties) {
        this.dynamo = dynamo;
        this.table = properties.shipments().table();
    }

    @Override
    public void put(ShipmentItem item) {
        Map<String, AttributeValue> attributes = new HashMap<>();

        attributes.put("shipmentRef",
                AttributeValue.builder().s(item.shipmentRef()).build());

        attributes.put("manifestNo",
                AttributeValue.builder().s(item.manifestNo()).build());

        attributes.put("carrierId",
                AttributeValue.builder().s(item.carrierId()).build());

        attributes.put("dispatchDate",
                AttributeValue.builder().s(item.dispatchDate().toString()).build());

        attributes.put("registeredAt",
                AttributeValue.builder().s(item.registeredAt().toString()).build());

        attributes.put("state",
                AttributeValue.builder().s(item.state().name()).build());

        attributes.put("parcelCount",
                AttributeValue.builder().n(String.valueOf(item.parcelCount())).build());

        attributes.put("totalCharge",
                AttributeValue.builder().n(item.totalCharge().toPlainString()).build());

        attributes.put("manifestKey",
                AttributeValue.builder().s(item.manifestKey()).build());

        PutItemRequest request = PutItemRequest.builder()
                .tableName(table)
                .item(attributes)
                .build();

        dynamo.putItem(request);
    }

    @Override
    public Optional<ShipmentItem> get(String shipmentRef) {
        GetItemRequest request = GetItemRequest.builder()
                .tableName(table)
                .key(Map.of("shipmentRef",
                        AttributeValue.builder().s(shipmentRef).build()))
                .consistentRead(true)
                .build();

        Map<String, AttributeValue> item = dynamo.getItem(request).item();

        if (item.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(toShipment(item));
    }

    @Override
    public boolean manifestExists(String manifestNo) {
        QueryRequest request = QueryRequest.builder()
                .tableName(table)
                .indexName(MANIFEST_INDEX)
                .keyConditionExpression("manifestNo = :m")
                .expressionAttributeValues(Map.of(":m",
                        AttributeValue.builder().s(manifestNo).build()))
                .limit(1)
                .build();
        return !dynamo.query(request).items().isEmpty();
    }

    @Override
    public List<ShipmentItem> listByCarrier(String carrierId) {
        QueryRequest request = QueryRequest.builder()
                .tableName(table)
                .indexName(CARRIER_DISPATCH_INDEX)
                .keyConditionExpression("carrierId = :c")
                .expressionAttributeValues(Map.of(":c",
                        AttributeValue.builder().s(carrierId).build()))
                .scanIndexForward(true)
                .build();

        List<ShipmentItem> shipments = new ArrayList<>();

        for (Map<String, AttributeValue> item :
                dynamo.queryPaginator(request).items()) {

            shipments.add(toShipment(item));
        }
        return shipments;
    }

    @Override
    public void remove(String shipmentRef) {
        DeleteItemRequest request = DeleteItemRequest.builder()
                .tableName(table)
                .key(Map.of("shipmentRef",
                        AttributeValue.builder().s(shipmentRef).build()))
                .build();

        dynamo.deleteItem(request);
    }

    private ShipmentItem toShipment(Map<String, AttributeValue> item) {

        return new ShipmentItem(
                item.get("shipmentRef").s(),
                item.get("manifestNo").s(),
                item.get("carrierId").s(),
                LocalDate.parse(item.get("dispatchDate").s()),
                Instant.parse(item.get("registeredAt").s()),
                ShipmentState.valueOf(item.get("state").s()),
                Integer.parseInt(item.get("parcelCount").n()),
                new BigDecimal(item.get("totalCharge").n()),
                item.get("manifestKey").s()
        );
    }
}
