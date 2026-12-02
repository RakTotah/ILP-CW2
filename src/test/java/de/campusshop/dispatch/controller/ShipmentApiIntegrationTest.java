package de.campusshop.dispatch.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.campusshop.dispatch.dto.CarrierDto;
import de.campusshop.dispatch.dto.DispatchManifest;
import de.campusshop.dispatch.dto.ParcelDto;
import de.campusshop.dispatch.model.ShipmentItem;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.util.Assert;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Drives the whole API in-process with the {@code inmemory} profile (in-memory S3 and DynamoDB
 * replacements) and simulated tariffs, so no Docker is needed.
 */
@SpringBootTest(properties = "tariff-service.mode=simulation")
@ActiveProfiles("inmemory")
@AutoConfigureMockMvc
class ShipmentApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void healthIsUp() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void unknownEndpointReturnsWithFailure() throws Exception {
        mvc.perform(get("/foo")).andExpect(status().is(404));
    }

    @Test
    void registerReadListAndDelete() throws Exception {

        // Post shipment
        MvcResult response = mvc.perform(
                post("/dispatch/manifests")
                        .header("Content-Type", "application/json")
                        .content("""
{
"manifestNo":
"1"
,
"carrier": {
"carrierId":
"200"
,
"name": "Campus Couriers"
,
"contactEmail":
"ops@campus-couriers.example" },
"dispatchDate": "2026-11-20"
,
"parcels": [
{ "tariffCode": "TRF-1"
,
"weightKg": 2.5 },
{ "tariffCode": "TRF-350"
,
"weightKg": 1.0 }
] }'
                                """)
                        )
                .andExpect(status().is(201)).andReturn();
        String shipmentRef = new ObjectMapper()
                .readValue(response.getResponse().getContentAsString(), HashMap.class).get("shipmentRef").toString();
        String carrierId = new ObjectMapper()
                .readValue(response.getResponse().getContentAsString(), HashMap.class).get("carrierId").toString();

        // Get requests
        mvc.perform(get(("/shipments/" + shipmentRef))).andExpect(status().is(200));
        mvc.perform(get(("/shipments/" + shipmentRef + "/manifest"))).andExpect(status().is(200));
        mvc.perform(get(("/carriers/" + carrierId + "/shipments"))).andExpect(status().is(200));

        // Delete shipment
        mvc.perform(delete(("/shipments/" + shipmentRef))).andExpect(status().is(204));

        // Check if the shipment and its manifest were deleted from DynamoDB and s3 respectively
        mvc.perform(get(("/shipments/" + shipmentRef))).andExpect(status().is(404));
        mvc.perform(get(("/shipments/" + shipmentRef + "/manifest"))).andExpect(status().is(404));
    }

    @Test
    void invalidManifestsAreRejected() throws Exception {

        // Missing carrierId
        mvc.perform(
                post("/dispatch/manifests")
                        .header("Content-Type", "application/json")
                        .content("""
{
"manifestNo":
"6d5c4b3a-2f1e-4d0c-9b8a-7f6e5d4c3b2a"
,
"carrier": {
"carrierId":
""
,
"name": "Campus Couriers"
,
"contactEmail":
"ops@campus-couriers.example" },
"dispatchDate": "2026-11-20"
,
"parcels": [
{ "tariffCode": "TRF-1"
,
"weightKg": 2.5 },
{ "tariffCode": "TRF-350"
,
"weightKg": 1.0 }
] }'
                                """)
        ).andExpect(status().is(400));


        // Invalid contactEmail
        mvc.perform(
                post("/dispatch/manifests")
                        .header("Content-Type", "application/json")
                        .content("""
{
"manifestNo":
"6d5c4b3a-2f1e-4d0c-9b8a-7f6e5d4c3b2a"
,
"carrier": {
"carrierId":
"9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b"
,
"name": "Campus Couriers"
,
"contactEmail":
"youtube.com" },
"dispatchDate": "2026-11-20"
,
"parcels": [
{ "tariffCode": "TRF-1"
,
"weightKg": 2.5 },
{ "tariffCode": "TRF-350"
,
"weightKg": 1.0 }
] }'
                                """)
        ).andExpect(status().is(400));

        // Empty parcels
        mvc.perform(
                post("/dispatch/manifests")
                        .header("Content-Type", "application/json")
                        .content("""
{
"manifestNo":
"6d5c4b3a-2f1e-4d0c-9b8a-7f6e5d4c3b2a"
,
"carrier": {
"carrierId":
"9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b"
,
"name": "Campus Couriers"
,
"contactEmail":
"ops@campus-couriers.example" },
"dispatchDate": "2026-11-20"
,
"parcels": [] }'
                                """)
        ).andExpect(status().is(400));

        // Weight of a parcel is <=0
        mvc.perform(
                post("/dispatch/manifests")
                        .header("Content-Type", "application/json")
                        .content("""
{
"manifestNo":
"6d5c4b3a-2f1e-4d0c-9b8a-7f6e5d4c3b2a"
,
"carrier": {
"carrierId":
"9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b"
,
"name": "Campus Couriers"
,
"contactEmail":
"ops@campus-couriers.example" },
"dispatchDate": "2026-11-20"
,
"parcels": [
{ "tariffCode": "TRF-1"
,
"weightKg": 2.5 },
{ "tariffCode": "TRF-350"
,
"weightKg": -100.0 }
] }'
                                """)
        ).andExpect(status().is(400));
    }

    @Test
    void duplicateManifestIsAConflict() throws Exception {

        // Post first shipment, expected to work normally
        mvc.perform(
                        post("/dispatch/manifests")
                                .header("Content-Type", "application/json")
                                .content("""
{
"manifestNo":
"6d5c4b3a-2f1e-4d0c-9b8a-7f6e5d4c3b2a"
,
"carrier": {
"carrierId":
"9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b"
,
"name": "Campus Couriers"
,
"contactEmail":
"ops@campus-couriers.example" },
"dispatchDate": "2026-11-20"
,
"parcels": [
{ "tariffCode": "TRF-1"
,
"weightKg": 2.5 },
{ "tariffCode": "TRF-350"
,
"weightKg": 1.0 }
] }'
                                """)
                ).andExpect(status().is(201));

        // Post the same shipment again, expected to return with 409
        mvc.perform(
                post("/dispatch/manifests")
                        .header("Content-Type", "application/json")
                        .content("""
{
"manifestNo":
"6d5c4b3a-2f1e-4d0c-9b8a-7f6e5d4c3b2a"
,
"carrier": {
"carrierId":
"9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b"
,
"name": "Campus Couriers"
,
"contactEmail":
"ops@campus-couriers.example" },
"dispatchDate": "2026-11-20"
,
"parcels": [
{ "tariffCode": "TRF-1"
,
"weightKg": 2.5 },
{ "tariffCode": "TRF-350"
,
"weightKg": 1.0 }
] }'
                                """)
        ).andExpect(status().is(409));
    }

    @Test
    void listByCarrierSortsByOldestDispatchDate() throws Exception {

        // We post 3 identical manifests, with the only difference being the manifestNo and the dispatchDate.
        // The dates are set up in a way that the correct sort would list shipments 1, 2, and 3 in that order.

        mvc.perform(
                post("/dispatch/manifests")
                        .header("Content-Type", "application/json")
                        .content("""
{
"manifestNo":
"2"
,
"carrier": {
"carrierId":
"200"
,
"name": "Campus Couriers"
,
"contactEmail":
"ops@campus-couriers.example" },
"dispatchDate": "2026-11-20"
,
"parcels": [
{ "tariffCode": "TRF-1"
,
"weightKg": 2.5 },
{ "tariffCode": "TRF-350"
,
"weightKg": 1.0 }
] }'
                                """)
        );

        mvc.perform(
                post("/dispatch/manifests")
                        .header("Content-Type", "application/json")
                        .content("""
{
"manifestNo":
"3"
,
"carrier": {
"carrierId":
"200"
,
"name": "Campus Couriers"
,
"contactEmail":
"ops@campus-couriers.example" },
"dispatchDate": "2026-12-20"
,
"parcels": [
{ "tariffCode": "TRF-1"
,
"weightKg": 2.5 },
{ "tariffCode": "TRF-350"
,
"weightKg": 1.0 }
] }'
                                """)
        );

        mvc.perform(
                post("/dispatch/manifests")
                        .header("Content-Type", "application/json")
                        .content("""
{
"manifestNo":
"1"
,
"carrier": {
"carrierId":
"200"
,
"name": "Campus Couriers"
,
"contactEmail":
"ops@campus-couriers.example" },
"dispatchDate": "2026-11-15"
,
"parcels": [
{ "tariffCode": "TRF-1"
,
"weightKg": 2.5 },
{ "tariffCode": "TRF-350"
,
"weightKg": 1.0 }
] }'
                                """)
        );

        List<HashMap<String, String>> items = new ObjectMapper().readValue(
                (mvc.perform(
                                get("/carriers/" + "200" + "/shipments"))
                        .andExpect(status().is(200)))
                        .andReturn().getResponse().getContentAsString(),
                new TypeReference<List<HashMap<String,String>>>() {}
        );

        assertEquals(List.of(1,2,3), items.stream()
                .map(x -> Integer.parseInt(x.get("manifestNo")))
                .toList());
    }

    @Test
    void listByCarrierOnlyIncludesShipmentsByThatCarrier() throws Exception {

        // We post 4 manifests, 3 of which belong to the same carrier.
        // Listing by carrier should only return shipments 40, 20, and 30 in that order (due to date sorting).

        mvc.perform(
                post("/dispatch/manifests")
                        .header("Content-Type", "application/json")
                        .content("""
{
"manifestNo":
"20"
,
"carrier": {
"carrierId":
"300"
,
"name": "Campus Couriers"
,
"contactEmail":
"ops@campus-couriers.example" },
"dispatchDate": "2026-11-20"
,
"parcels": [
{ "tariffCode": "TRF-1"
,
"weightKg": 2.5 },
{ "tariffCode": "TRF-350"
,
"weightKg": 1.0 }
] }'
                                """)
        );

        mvc.perform(
                post("/dispatch/manifests")
                        .header("Content-Type", "application/json")
                        .content("""
{
"manifestNo":
"30"
,
"carrier": {
"carrierId":
"300"
,
"name": "Campus Couriers"
,
"contactEmail":
"ops@campus-couriers.example" },
"dispatchDate": "2026-12-20"
,
"parcels": [
{ "tariffCode": "TRF-1"
,
"weightKg": 2.5 },
{ "tariffCode": "TRF-350"
,
"weightKg": 1.0 }
] }'
                                """)
        );

        mvc.perform(
                post("/dispatch/manifests")
                        .header("Content-Type", "application/json")
                        .content("""
{
"manifestNo":
"10"
,
"carrier": {
"carrierId":
"301"
,
"name": "Campus Couriers"
,
"contactEmail":
"ops@campus-couriers.example" },
"dispatchDate": "2026-11-15"
,
"parcels": [
{ "tariffCode": "TRF-1"
,
"weightKg": 2.5 },
{ "tariffCode": "TRF-350"
,
"weightKg": 1.0 }
] }'
                                """)
        );

        mvc.perform(
                post("/dispatch/manifests")
                        .header("Content-Type", "application/json")
                        .content("""
{
"manifestNo":
"40"
,
"carrier": {
"carrierId":
"300"
,
"name": "Campus Couriers"
,
"contactEmail":
"ops@campus-couriers.example" },
"dispatchDate": "2026-11-15"
,
"parcels": [
{ "tariffCode": "TRF-1"
,
"weightKg": 2.5 },
{ "tariffCode": "TRF-350"
,
"weightKg": 1.0 }
] }'
                                """)
        );

        List<HashMap<String, String>> items = new ObjectMapper().readValue(
                (mvc.perform(
                                get("/carriers/" + "300" + "/shipments"))
                        .andExpect(status().is(200)))
                        .andReturn().getResponse().getContentAsString(),
                new TypeReference<List<HashMap<String,String>>>() {}
        );

        assertEquals(List.of(40,20,30), items.stream()
                .map(x -> Integer.parseInt(x.get("manifestNo")))
                .toList());
    }
}
