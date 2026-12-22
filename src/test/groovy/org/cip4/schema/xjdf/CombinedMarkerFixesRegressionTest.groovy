package org.cip4.schema.xjdf

import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test

import javax.xml.XMLConstants
import javax.xml.transform.stream.StreamSource
import javax.xml.validation.Schema
import javax.xml.validation.SchemaFactory
import java.nio.file.Files
import java.nio.file.Paths
import org.xml.sax.SAXException

import static org.junit.jupiter.api.Assertions.assertThrows

class CombinedMarkerFixesRegressionTest {

    private static final String NS = "http://www.CIP4.org/JDFSchema_2_0"
    private static Schema schema

    @BeforeAll
    static void setUp() {
        SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI)
        Files.newInputStream(Paths.get("xjdf.xsd")).withCloseable { inputStream ->
            schema = factory.newSchema(new StreamSource(inputStream))
        }
    }

    @Test
    void signatureCellSupportsUnprintedSidesAndTrimSpine() {
        assertValid("<SignatureCell xmlns='${NS}' Sides='Unprinted' TrimSpine='1.5'/>")
        assertInvalid("<SignatureCell xmlns='${NS}' Sides='Invalid'/>")
        assertInvalid("<SignatureCell xmlns='${NS}' TrimSpine='left'/>")
    }

    @Test
    void mediaSupportsPs9IsoPaperSubstrate() {
        assertValid("<Media xmlns='${NS}' MediaType='Paper' ISOPaperSubstrate='PS9' BackISOPaperSubstrate='PS9'/>")
        assertInvalid("<Media xmlns='${NS}' MediaType='Paper' ISOPaperSubstrate='PS10'/>")
    }

    @Test
    void inheritedQueryLanguagesAndSubscriptionLanguagesRemainDistinct() {
        assertValid(
                "<QueryKnownDevices xmlns='${NS}' Languages='en-US'>" +
                        "<Header DeviceID='dev1' Time='2026-01-01T10:00:00Z'/>" +
                        "</QueryKnownDevices>"
        )

        assertValid(
                "<QueryStatus xmlns='${NS}' Languages='en-US'>" +
                        "<Header DeviceID='dev1' ID='q1' Time='2026-01-01T10:00:00Z'/>" +
                        "<Subscription URL='https://example.com/signal' Languages='de-DE'/>" +
                        "</QueryStatus>"
        )
    }

    @Test
    void responseFamilyCardinalityAndKnownSubscriptionsListAreBothEnforced() {
        assertValid(
                "<ResponseGangStatus xmlns='${NS}'>" +
                        "<Header DeviceID='dev1' Time='2026-01-01T10:00:00Z'/>" +
                        "<SubscriptionInfo ChannelID='ch1' MessageType='SignalGangStatus'>" +
                        "<Subscription URL='https://example.com/signal'/>" +
                        "</SubscriptionInfo>" +
                        "</ResponseGangStatus>"
        )

        assertInvalid(
                "<ResponseGangStatus xmlns='${NS}'>" +
                        "<Header DeviceID='dev1' Time='2026-01-01T10:00:00Z'/>" +
                        "<SubscriptionInfo ChannelID='ch1' MessageType='SignalGangStatus'>" +
                        "<Subscription URL='https://example.com/signal'/>" +
                        "</SubscriptionInfo>" +
                        "<SubscriptionInfo ChannelID='ch2' MessageType='SignalGangStatus'>" +
                        "<Subscription URL='https://example.com/signal2'/>" +
                        "</SubscriptionInfo>" +
                        "</ResponseGangStatus>"
        )

        assertInvalid(
                "<ResponseStatus xmlns='${NS}'>" +
                        "<Header DeviceID='dev1' Time='2026-01-01T10:00:00Z'/>" +
                        "<SubscriptionInfo MessageType='SignalStatus'>" +
                        "<Subscription URL='https://example.com/signal'/>" +
                        "</SubscriptionInfo>" +
                        "</ResponseStatus>"
        )

        assertValid(
                "<ResponseKnownSubscriptions xmlns='${NS}'>" +
                        "<Header DeviceID='dev1' Time='2026-01-01T10:00:00Z'/>" +
                        "<SubscriptionInfo ChannelID='ch1' MessageType='SignalStatus'>" +
                        "<Subscription URL='https://example.com/signal'/>" +
                        "</SubscriptionInfo>" +
                        "<SubscriptionInfo ChannelID='ch2' MessageType='SignalStatus'>" +
                        "<Subscription URL='https://example.com/signal2'/>" +
                        "</SubscriptionInfo>" +
                        "</ResponseKnownSubscriptions>"
        )
    }

    @Test
    void dctAndQualityControlUseUpdatedTypesAndEnums() {
        assertValid("<DCTParams xmlns='${NS}' HuffTable='0 1 2.5' QuantTable='1 2 3'/>")
        assertInvalid("<DCTParams xmlns='${NS}' HuffTable='a b'/>")

        assertValid("<QualityControlParams xmlns='${NS}' QualityBase='Master'/>")
        assertInvalid("<QualityControlParams xmlns='${NS}' QualityBase='Standard'/>")
    }

    @Test
    void signalResourceAndSignalStatusSupportReplaceAttributes() {
        assertValid(
                "<SignalResource xmlns='${NS}' ReplaceAfter='2026-01-01T10:00:00Z' ReplaceBefore='2026-01-01T11:00:00Z'>" +
                        "<Header DeviceID='dev1' Time='2026-01-01T11:00:00Z'/>" +
                        "</SignalResource>"
        )
        assertInvalid(
                "<SignalResource xmlns='${NS}' ReplaceAfter='tomorrow'>" +
                        "<Header DeviceID='dev1' Time='2026-01-01T11:00:00Z'/>" +
                        "</SignalResource>"
        )

        assertValid(
                "<SignalStatus xmlns='${NS}' ReplaceAfter='2026-01-01T10:00:00Z' ReplaceBefore='2026-01-01T11:00:00Z'>" +
                        "<Header DeviceID='dev1' Time='2026-01-01T11:00:00Z'/>" +
                        "<DeviceInfo Status='Idle'/>" +
                        "</SignalStatus>"
        )
        assertInvalid(
                "<SignalStatus xmlns='${NS}' ReplaceBefore='invalid-date'>" +
                        "<Header DeviceID='dev1' Time='2026-01-01T11:00:00Z'/>" +
                        "<DeviceInfo Status='Idle'/>" +
                        "</SignalStatus>"
        )
    }

    @Test
    void toolSupportsManufacturerFieldsAndRejectsUnknownSameNamespaceAttributes() {
        assertValid(
                "<Tool xmlns='${NS}' Manufacturer='Acme' ManufacturerURL='https://example.com/tool'/>"
        )
        assertInvalid(
                "<Tool xmlns='${NS}' ManufacturerName='Acme'/>"
        )
    }

    private static void assertValid(String xml) {
        schema.newValidator().validate(new StreamSource(new StringReader(xml)))
    }

    private static void assertInvalid(String xml) {
        assertThrows(SAXException.class) {
            schema.newValidator().validate(new StreamSource(new StringReader(xml)))
        }
    }
}
